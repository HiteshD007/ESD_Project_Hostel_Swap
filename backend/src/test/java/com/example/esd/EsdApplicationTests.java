package com.example.esd;

import com.example.esd.entity.Hostel;
import com.example.esd.entity.RoomAllocation;
import com.example.esd.repository.RoomAllocationRepository;
import com.example.esd.repository.UserRepository;
import com.jayway.jsonpath.JsonPath;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.List;
import java.util.function.Predicate;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@Import(EmbeddedPostgresConfig.class)
@Transactional
class EsdApplicationTests {

    @Autowired MockMvc mvc;
    @Autowired UserRepository users;
    @Autowired RoomAllocationRepository allocations;
    @Autowired JdbcTemplate jdbc;
    @Autowired jakarta.persistence.EntityManager em;

    // ------------------------------------------------------------------ helpers

    String login(String username, String password) throws Exception {
        String body = mvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"username\":\"" + username + "\",\"password\":\"" + password + "\"}"))
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsString();
        return "Bearer " + JsonPath.read(body, "$.accessToken");
    }

    String as(RoomAllocation a) throws Exception { return login(a.getUser().getRollNo(), "Welcome@123"); }
    String admin() throws Exception { return login("admin", "Admin@123"); }

    ResultActions postJson(String token, String url, String json) throws Exception {
        return mvc.perform(post(url).header("Authorization", token).contentType(MediaType.APPLICATION_JSON).content(json));
    }

    ResultActions getAs(String token, String url) throws Exception {
        return mvc.perform(get(url).header("Authorization", token));
    }

    String id(ResultActions r) throws Exception {
        return JsonPath.read(r.andReturn().getResponse().getContentAsString(), "$.id");
    }

    List<RoomAllocation> rooms(Predicate<RoomAllocation> filter) {
        return allocations.findAllWithUser().stream().filter(filter).toList();
    }

    static Predicate<RoomAllocation> in(Hostel h) { return a -> a.getHostel() == h; }
    static Predicate<RoomAllocation> on(Hostel h, int floor) { return a -> a.getHostel() == h && a.getFloor() == floor; }

    String roomOf(String roll) {
        RoomAllocation a = allocations.findByUserId(users.findByRollNoIgnoreCase(roll).orElseThrow().getId()).orElseThrow();
        return a.label();
    }

    void setDeadline(Instant deadline) throws Exception {
        mvc.perform(put("/api/admin/settings").header("Authorization", admin()).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"requestDeadline\":\"" + deadline + "\"}"))
                .andExpect(status().isOk());
    }

    // ------------------------------------------------------------------ schema

    @Test
    void schemaHasTheTablesAndTheCollegeAllocation() {
        List<String> tables = jdbc.queryForList(
                "select table_name from information_schema.tables where table_schema = 'public' order by 1", String.class);
        assertThat(tables).contains("users", "accounts", "hostel_room_allocation", "room_change_request", "app_settings", "refresh_tokens");
        assertThat(allocations.count()).isEqualTo(153);
        assertThat(jdbc.queryForObject("select count(*) from accounts where provider_id = 'credential'", Integer.class)).isEqualTo(154);
        // the sheet has no emails
        assertThat(jdbc.queryForObject("select count(*) from users where email is null", Integer.class)).isEqualTo(153);
        // B568A = Bhaskara, floor 5, room 568A
        assertThat(jdbc.queryForMap("select a.hostel, a.floor, a.room from hostel_room_allocation a join users u on u.id = a.user_id"
                + " where u.roll_no = 'MT2000142'")).containsEntry("hostel", "BHASKARA").containsEntry("floor", 5).containsEntry("room", "568A");
        assertThat(jdbc.queryForList("select distinct floor from hostel_room_allocation where hostel = 'LILAVATI' order by 1", Integer.class))
                .containsExactly(1, 2, 3, 4, 5);
        assertThat(jdbc.queryForList("select distinct floor from hostel_room_allocation where hostel = 'BHASKARA' order by 1", Integer.class))
                .containsExactly(3, 4, 5, 6);
    }

    @Test
    void requestForARoomWithoutAFloorIsRejectedByTheDatabase() {
        String userId = jdbc.queryForObject("select id::text from users where roll_no = 'MT2000001'", String.class);
        assertThatThrownBy(() -> jdbc.update("insert into room_change_request (created_by, to_hostel, to_room, from_hostel, from_floor, from_room)"
                + " values (?::uuid, 'BHASKARA', '521A', 'LILAVATI', 1, '103A')", userId)).hasMessageContaining("chk_room_needs_floor");
    }

    @Test
    void credentialAccountWithoutPasswordIsRejectedByTheDatabase() {
        String userId = jdbc.queryForObject("select id::text from users limit 1", String.class);
        assertThatThrownBy(() -> jdbc.update(
                "insert into accounts (user_id, provider_id, account_id) values (?::uuid, 'credential', 'x@iiitb.ac.in')", userId))
                .hasMessageContaining("chk_credential_password");
    }

    // ------------------------------------------------------------------ auth

    @Test
    void loginWithRollNumber() throws Exception {
        login("mt2000001", "Welcome@123");
        mvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
                .content("{\"username\":\"MT2000001\",\"password\":\"wrong\"}")).andExpect(status().isUnauthorized());
        mvc.perform(get("/api/me")).andExpect(status().isUnauthorized());
        getAs(login("MT2000001", "Welcome@123"), "/api/admin/stats").andExpect(status().isForbidden());
        mvc.perform(post("/api/auth/signup").contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isNotFound()); // there is no sign-up
        getAs(login("MT2000001", "Welcome@123"), "/api/me")
                .andExpect(jsonPath("$.name").value("Test Student 001"))
                .andExpect(jsonPath("$.room.label").value("L103A"))
                .andExpect(jsonPath("$.room.floor").value(1));
    }

    // ------------------------------------------------------------------ access + refresh tokens

    String loginBody(String user, String password) throws Exception {
        return mvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"username\":\"" + user + "\",\"password\":\"" + password + "\"}"))
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsString();
    }

    ResultActions refresh(String refreshToken) throws Exception {
        return mvc.perform(post("/api/auth/refresh").contentType(MediaType.APPLICATION_JSON)
                .content("{\"refreshToken\":\"" + refreshToken + "\"}"));
    }

    @Test
    void loginGivesAShortAccessTokenAndARefreshTokenStoredOnlyAsAHash() throws Exception {
        String body = loginBody("MT2000001", "Welcome@123");
        String refresh = JsonPath.read(body, "$.refreshToken");
        assertThat((Integer) JsonPath.read(body, "$.expiresIn")).isEqualTo(15 * 60);
        assertThat((String) JsonPath.read(body, "$.tokenType")).isEqualTo("Bearer");
        getAs("Bearer " + JsonPath.read(body, "$.accessToken"), "/api/me").andExpect(status().isOk());
        // the refresh token is not an access token
        getAs("Bearer " + refresh, "/api/me").andExpect(status().isUnauthorized());
        // only its hash is in the database
        assertThat(jdbc.queryForObject("select count(*) from refresh_tokens where token_hash = ?", Integer.class, refresh)).isZero();
        assertThat(jdbc.queryForObject("select count(*) from refresh_tokens t join users u on u.id = t.user_id"
                + " where u.roll_no = 'MT2000001' and t.revoked_at is null", Integer.class)).isEqualTo(1);
    }

    @Test
    void refreshRotatesAndEachRefreshTokenWorksOnce() throws Exception {
        String first = JsonPath.read(loginBody("MT2000001", "Welcome@123"), "$.refreshToken");
        String body = refresh(first).andExpect(status().isOk())
                .andExpect(jsonPath("$.user.rollNo").value("MT2000001")).andReturn().getResponse().getContentAsString();
        String second = JsonPath.read(body, "$.refreshToken");
        assertThat(second).isNotEqualTo(first);
        getAs("Bearer " + JsonPath.read(body, "$.accessToken"), "/api/me").andExpect(status().isOk());
        refresh(first).andExpect(status().isUnauthorized());   // already used
        refresh(second).andExpect(status().isOk());
        refresh("made-up-token").andExpect(status().isUnauthorized());
    }

    @Test
    void logoutRevokesTheRefreshToken() throws Exception {
        String refresh = JsonPath.read(loginBody("MT2000001", "Welcome@123"), "$.refreshToken");
        mvc.perform(post("/api/auth/logout").contentType(MediaType.APPLICATION_JSON)
                .content("{\"refreshToken\":\"" + refresh + "\"}")).andExpect(status().isNoContent());
        refresh(refresh).andExpect(status().isUnauthorized());
    }

    @Test
    void expiredRefreshTokenIsRefused() throws Exception {
        String refresh = JsonPath.read(loginBody("MT2000001", "Welcome@123"), "$.refreshToken");
        jdbc.update("update refresh_tokens set expires_at = now() - interval '1 minute'");
        em.clear(); // forget the copy Hibernate holds in this test transaction
        refresh(refresh).andExpect(status().isUnauthorized());
    }

    @Test
    void changingThePasswordSignsOutOtherSessions() throws Exception {
        String other = JsonPath.read(loginBody("MT2000001", "Welcome@123"), "$.refreshToken");
        String body = loginBody("MT2000001", "Welcome@123");
        String changed = mvc.perform(put("/api/me/password").header("Authorization", "Bearer " + JsonPath.read(body, "$.accessToken"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"currentPassword\":\"Welcome@123\",\"newPassword\":\"NewPass@123\"}"))
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsString();
        refresh(other).andExpect(status().isUnauthorized());
        refresh(JsonPath.read(body, "$.refreshToken")).andExpect(status().isUnauthorized());
        refresh(JsonPath.read(changed, "$.refreshToken")).andExpect(status().isOk()); // this session continues
        login("MT2000001", "NewPass@123");
    }

    ResultActions loginAs(String role, String user, String password) throws Exception {
        return mvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
                .content("{\"username\":\"" + user + "\",\"password\":\"" + password + "\",\"role\":\"" + role + "\"}"));
    }

    @Test
    void studentAndAdminLoginOnlyAcceptTheirOwnAccounts() throws Exception {
        loginAs("STUDENT", "MT2000001", "Welcome@123").andExpect(status().isOk());
        loginAs("ADMIN", "admin", "Admin@123").andExpect(status().isOk()).andExpect(jsonPath("$.user.role").value("ADMIN"));
        loginAs("ADMIN", "MT2000001", "Welcome@123").andExpect(status().isUnauthorized());
        loginAs("STUDENT", "admin", "Admin@123").andExpect(status().isUnauthorized());
    }

    @Test
    void microsoftButtonIsHiddenWithoutCredentials() throws Exception {
        mvc.perform(get("/api/auth/providers")).andExpect(jsonPath("$.microsoft").value(false));
    }

    // ------------------------------------------------------------------ requests

    @Test
    void requestToStudentIsAcceptedAndRoomsSwap() throws Exception {
        RoomAllocation a = rooms(in(Hostel.LILAVATI)).get(0), b = rooms(in(Hostel.BHASKARA)).get(0);
        String la = a.label(), lb = b.label(), ra = a.getUser().getRollNo(), rb = b.getUser().getRollNo();
        String ta = as(a), tb = as(b);

        String req = id(postJson(ta, "/api/requests", "{\"targetRollNo\":\"" + rb + "\"}")
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.targetType").value("ROOM"))
                .andExpect(jsonPath("$.targetOccupant.rollNo").value(rb)));
        getAs(tb, "/api/requests/incoming").andExpect(jsonPath("$[?(@.id == '" + req + "')]").exists());

        postJson(tb, "/api/requests/" + req + "/accept", "").andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("ACCEPTED"))
                .andExpect(jsonPath("$.receivedRoom.label").value(lb));
        assertThat(roomOf(ra)).isEqualTo(lb);
        assertThat(roomOf(rb)).isEqualTo(la);
        getAs(ta, "/api/history/me").andExpect(jsonPath("$[0].fromRoom.label").value(la));
        getAs(tb, "/api/history/me").andExpect(jsonPath("$.length()").value(1));
        // uq_hostel_room is deferred to commit: check it now, it must hold after the swap
        jdbc.execute("SET CONSTRAINTS uq_hostel_room IMMEDIATE");
    }

    @Test
    void crossBlockRequestCanBeAcceptedByAnyoneInThatHostel() throws Exception {
        RoomAllocation a = rooms(in(Hostel.LILAVATI)).get(1), b = rooms(in(Hostel.BHASKARA)).get(5), c = rooms(in(Hostel.LILAVATI)).get(2);
        String req = id(postJson(as(a), "/api/requests", "{\"toHostel\":\"BHASKARA\"}"));
        getAs(as(c), "/api/requests/incoming").andExpect(jsonPath("$[?(@.id == '" + req + "')]").doesNotExist());
        postJson(as(c), "/api/requests/" + req + "/accept", "").andExpect(status().isForbidden());
        postJson(as(b), "/api/requests/" + req + "/reject", "").andExpect(status().isForbidden()); // only room requests can be rejected
        postJson(as(b), "/api/requests/" + req + "/accept", "").andExpect(jsonPath("$.status").value("ACCEPTED"));
        assertThat(roomOf(a.getUser().getRollNo())).startsWith("B");
    }

    @Test
    void floorRequestMatchesOnlyThatFloor() throws Exception {
        RoomAllocation a = rooms(in(Hostel.LILAVATI)).get(3);
        RoomAllocation onFloor = rooms(on(Hostel.BHASKARA, 4)).get(0), offFloor = rooms(on(Hostel.BHASKARA, 5)).get(0);
        postJson(as(a), "/api/requests", "{\"toHostel\":\"BHASKARA\",\"toFloor\":2}")
                .andExpect(status().isNotFound()); // nobody lives on Bhaskara floor 2
        String req = id(postJson(as(a), "/api/requests", "{\"toHostel\":\"BHASKARA\",\"toFloor\":4}"));
        postJson(as(offFloor), "/api/requests/" + req + "/accept", "").andExpect(status().isForbidden());
        String label = onFloor.label(), room = onFloor.getRoom();
        postJson(as(onFloor), "/api/requests/" + req + "/accept", "").andExpect(jsonPath("$.status").value("ACCEPTED"))
                .andExpect(jsonPath("$.receivedRoom.label").value(label));
        // to_room now records the room actually received
        assertThat(jdbc.queryForObject("select to_room from room_change_request where id = ?::uuid", String.class, req))
                .isEqualTo(room);
    }

    @Test
    void aRoomNeedsAFloor() throws Exception {
        RoomAllocation a = rooms(in(Hostel.LILAVATI)).get(8);
        postJson(as(a), "/api/requests", "{\"toHostel\":\"BHASKARA\",\"toRoom\":\"568A\"}").andExpect(status().isBadRequest());
        postJson(as(a), "/api/requests", "{\"toHostel\":\"BHASKARA\",\"toFloor\":4,\"toRoom\":\"568A\"}").andExpect(status().isNotFound());
        postJson(as(a), "/api/requests", "{\"toHostel\":\"BHASKARA\",\"toFloor\":5,\"toRoom\":\"B568A\"}").andExpect(status().isCreated())
                .andExpect(jsonPath("$.targetOccupant.rollNo").value("MT2000142"));
    }

    @Test
    void occupantCanRejectAndRequesterCanThenAskAgain() throws Exception {
        RoomAllocation a = rooms(in(Hostel.LILAVATI)).get(4), b = rooms(in(Hostel.LILAVATI)).get(5);
        String ta = as(a);
        // the full code in lower case works too, e.g. "l104a"
        String body = "{\"toHostel\":\"LILAVATI\",\"toFloor\":" + b.getFloor() + ",\"toRoom\":\"" + b.label().toLowerCase() + "\"}";
        String req = id(postJson(ta, "/api/requests", body));
        // one open request at a time
        postJson(ta, "/api/requests", "{\"toHostel\":\"BHASKARA\"}").andExpect(status().isConflict());
        postJson(as(b), "/api/requests/" + req + "/reject", "").andExpect(jsonPath("$.status").value("REJECTED"));
        postJson(as(b), "/api/requests/" + req + "/accept", "").andExpect(status().isConflict());
        postJson(ta, "/api/requests", "{\"toHostel\":\"BHASKARA\"}").andExpect(status().isCreated());
    }

    @Test
    void cannotRequestYourOwnHostelOrRoom() throws Exception {
        RoomAllocation a = rooms(in(Hostel.LILAVATI)).get(6);
        postJson(as(a), "/api/requests", "{\"toHostel\":\"LILAVATI\"}").andExpect(status().isBadRequest());
        postJson(as(a), "/api/requests", "{\"toHostel\":\"LILAVATI\",\"toFloor\":9,\"toRoom\":\"999\"}")
                .andExpect(status().isNotFound());
    }

    @Test
    void afterAcceptingTheResponderOwnOpenRequestIsClosed() throws Exception {
        RoomAllocation a = rooms(in(Hostel.LILAVATI)).get(7), b = rooms(in(Hostel.BHASKARA)).get(7);
        String tb = as(b);
        String bOwn = id(postJson(tb, "/api/requests", "{\"toHostel\":\"BHASKARA\",\"toFloor\":"
                + (b.getFloor() == 4 ? 5 : 4) + "}"));
        String req = id(postJson(as(a), "/api/requests", "{\"targetRollNo\":\"" + b.getUser().getRollNo() + "\"}"));
        postJson(tb, "/api/requests/" + req + "/accept", "").andExpect(jsonPath("$.status").value("ACCEPTED"));
        getAs(tb, "/api/requests/" + bOwn).andExpect(jsonPath("$.status").value("CLOSED"));
    }

    // ------------------------------------------------------------------ deadline

    @Test
    void afterTheEndDateNothingCanBeRequestedOrAccepted() throws Exception {
        RoomAllocation a = rooms(in(Hostel.LILAVATI)).get(20), b = rooms(in(Hostel.BHASKARA)).get(20), c = rooms(in(Hostel.LILAVATI)).get(21);
        String la = a.label();
        String req = id(postJson(as(a), "/api/requests", "{\"targetRollNo\":\"" + b.getUser().getRollNo() + "\"}"));
        setDeadline(Instant.now().minusSeconds(60));
        getAs(as(a), "/api/settings").andExpect(jsonPath("$.windowOpen").value(false));
        postJson(as(b), "/api/requests/" + req + "/accept", "").andExpect(status().isForbidden());
        postJson(as(c), "/api/requests", "{\"toHostel\":\"BHASKARA\"}").andExpect(status().isForbidden());
        assertThat(roomOf(a.getUser().getRollNo())).isEqualTo(la);
        // the college can still close leftover requests
        postJson(admin(), "/api/admin/requests/" + req + "/reject", "").andExpect(jsonPath("$.status").value("CLOSED"));
    }

    @Test
    void beforeTheEndDateSwapsWorkNormally() throws Exception {
        RoomAllocation a = rooms(in(Hostel.LILAVATI)).get(22), b = rooms(in(Hostel.BHASKARA)).get(22);
        setDeadline(Instant.now().plusSeconds(3600));
        String req = id(postJson(as(a), "/api/requests", "{\"targetRollNo\":\"" + b.getUser().getRollNo() + "\"}"));
        postJson(as(b), "/api/requests/" + req + "/accept", "").andExpect(jsonPath("$.status").value("ACCEPTED"));
    }

    // ------------------------------------------------------------------ admin

    @Test
    void importTakesTheCollegeSheetAsIsAndExportReflectsIt() throws Exception {
        String csv = """
                Rooms for MT2026,Name,Roll Number
                L104A,Test Student 001,MT2000001
                L103A,Test Student 002,MT2000002
                B199A,New Student,MT2099001
                """;
        mvc.perform(multipart("/api/admin/allocations/import")
                        .file(new MockMultipartFile("file", "a.csv", "text/csv", csv.getBytes()))
                        .header("Authorization", admin()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.created").value(1))
                .andExpect(jsonPath("$.moved").value(2));
        assertThat(roomOf("MT2000001")).isEqualTo("L104A");
        assertThat(roomOf("MT2000002")).isEqualTo("L103A");
        assertThat(roomOf("MT2099001")).isEqualTo("B199A");
        String out = getAs(admin(), "/api/admin/allocations/export").andReturn().getResponse().getContentAsString();
        assertThat(out).startsWith("room,name,roll_no,email\n").contains("B199A,New Student,MT2099001,\n");
    }

    @Test
    void importedStudentsGetTheirOwnRandomPasswordAndMustChangeIt() throws Exception {
        String csv = """
                Rooms for MT2026,Name,Roll Number
                B199A,New Student,MT2099001
                B198A,Other Student,MT2099002
                L103A,Test Student 001,MT2000001
                """;
        String body = mvc.perform(multipart("/api/admin/allocations/import")
                        .file(new MockMultipartFile("file", "a.csv", "text/csv", csv.getBytes()))
                        .header("Authorization", admin()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.created").value(2))
                .andExpect(jsonPath("$.credentials.length()").value(2))   // only NEW students get a password
                .andReturn().getResponse().getContentAsString();
        String p1 = JsonPath.<List<String>>read(body, "$.credentials[?(@.rollNo == 'MT2099001')].password").get(0);
        String p2 = JsonPath.<List<String>>read(body, "$.credentials[?(@.rollNo == 'MT2099002')].password").get(0);
        assertThat(p1).matches("[A-Za-z2-9]{4}-[A-Za-z2-9]{4}-[A-Za-z2-9]{4}").isNotEqualTo(p2);
        assertThat(JsonPath.<List<String>>read(body, "$.credentials[?(@.rollNo == 'MT2099001')].room")).containsExactly("B199A");
        // plain passwords are not stored anywhere
        assertThat(jdbc.queryForObject("select count(*) from accounts where password_hash like ?", Integer.class, "%" + p1 + "%")).isZero();
        // nobody can use someone else's password
        mvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
                .content("{\"username\":\"MT2099002\",\"password\":\"" + p1 + "\"}")).andExpect(status().isUnauthorized());

        String token = login("MT2099001", p1);
        getAs(token, "/api/me").andExpect(status().isOk()).andExpect(jsonPath("$.mustChangePassword").value(true));
        getAs(token, "/api/requests/mine").andExpect(status().isForbidden());   // blocked until changed
        String changed = mvc.perform(put("/api/me/password").header("Authorization", token).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"currentPassword\":\"" + p1 + "\",\"newPassword\":\"MyOwnPass@1\"}"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.user.mustChangePassword").value(false))
                .andReturn().getResponse().getContentAsString();
        getAs("Bearer " + JsonPath.read(changed, "$.accessToken"), "/api/requests/mine").andExpect(status().isOk());
        mvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
                .content("{\"username\":\"MT2099001\",\"password\":\"" + p1 + "\"}")).andExpect(status().isUnauthorized());
    }

    @Test
    void lostPasswordFileCanBeRegeneratedForStudentsWhoHaveNotSignedIn() throws Exception {
        String csv = """
                Rooms for MT2026,Name,Roll Number
                B199A,New Student,MT2099001
                B198A,Other Student,MT2099002
                """;
        String body = mvc.perform(multipart("/api/admin/allocations/import")
                        .file(new MockMultipartFile("file", "a.csv", "text/csv", csv.getBytes())).header("Authorization", admin()))
                .andReturn().getResponse().getContentAsString();
        String old1 = JsonPath.<List<String>>read(body, "$.credentials[?(@.rollNo == 'MT2099001')].password").get(0);
        String old2 = JsonPath.<List<String>>read(body, "$.credentials[?(@.rollNo == 'MT2099002')].password").get(0);
        // the second student signs in and picks their own password
        mvc.perform(put("/api/me/password").header("Authorization", login("MT2099002", old2)).contentType(MediaType.APPLICATION_JSON)
                .content("{\"currentPassword\":\"" + old2 + "\",\"newPassword\":\"Mine@12345\"}")).andExpect(status().isOk());
        getAs(admin(), "/api/admin/stats").andExpect(jsonPath("$.notSignedIn").value(1));

        // uploading the same sheet again creates no passwords: both students already exist
        mvc.perform(multipart("/api/admin/allocations/import")
                        .file(new MockMultipartFile("file", "a.csv", "text/csv", csv.getBytes())).header("Authorization", admin()))
                .andExpect(jsonPath("$.created").value(0)).andExpect(jsonPath("$.credentials.length()").value(0));

        String regen = mvc.perform(post("/api/admin/students/reset-passwords-not-signed-in").header("Authorization", admin()))
                .andExpect(status().isOk()).andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].rollNo").value("MT2099001")).andExpect(jsonPath("$[0].room").value("B199A"))
                .andReturn().getResponse().getContentAsString();
        String fresh = JsonPath.read(regen, "$[0].password");
        assertThat(fresh).isNotEqualTo(old1);
        mvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
                .content("{\"username\":\"MT2099001\",\"password\":\"" + old1 + "\"}")).andExpect(status().isUnauthorized());
        login("MT2099001", fresh);
        login("MT2099002", "Mine@12345");   // untouched
    }

    @Test
    void adminCanResetAStudentsPassword() throws Exception {
        String oldRefresh = JsonPath.read(loginBody("MT2000001", "Welcome@123"), "$.refreshToken");
        String body = mvc.perform(post("/api/admin/students/mt2000001/reset-password").header("Authorization", admin()))
                .andExpect(status().isOk()).andExpect(jsonPath("$.rollNo").value("MT2000001"))
                .andReturn().getResponse().getContentAsString();
        String fresh = JsonPath.read(body, "$.password");
        refresh(oldRefresh).andExpect(status().isUnauthorized());                 // signed out everywhere
        mvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
                .content("{\"username\":\"MT2000001\",\"password\":\"Welcome@123\"}")).andExpect(status().isUnauthorized());
        getAs(login("MT2000001", fresh), "/api/me").andExpect(jsonPath("$.mustChangePassword").value(true));
        mvc.perform(post("/api/admin/students/admin/reset-password").header("Authorization", admin())).andExpect(status().isNotFound());
        mvc.perform(post("/api/admin/students/MT2000002/reset-password").header("Authorization", login("MT2000002", "Welcome@123")))
                .andExpect(status().isForbidden());
    }

    @Test
    void importRejectsBadRoomCodesAndImportsNothing() throws Exception {
        String csv = """
                Rooms for MT2026,Name,Roll Number
                L104A,Test Student 001,MT2000001
                X12,Someone,MT2099002
                """;
        mvc.perform(multipart("/api/admin/allocations/import")
                        .file(new MockMultipartFile("file", "a.csv", "text/csv", csv.getBytes()))
                        .header("Authorization", admin()))
                .andExpect(status().isBadRequest());
        assertThat(roomOf("MT2000001")).isEqualTo("L103A");
    }

    @Test
    void hostelBrowse() throws Exception {
        String t = admin();
        getAs(t, "/api/hostels").andExpect(jsonPath("$[0].hostel").value("LILAVATI"))
                .andExpect(jsonPath("$[0].floors.length()").value(5))
                .andExpect(jsonPath("$[1].floors.length()").value(4));
        getAs(t, "/api/hostels/BHASKARA/floors/5").andExpect(jsonPath("$[?(@.label == 'B568A')].student.rollNo").value("MT2000142"));
    }
}
