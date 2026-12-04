import { clsx } from 'clsx'
import { twMerge } from 'tailwind-merge'

/** Merge Tailwind classes; later ones win (shadcn helper). */
export function cn(...inputs) {
  return twMerge(clsx(inputs))
}
