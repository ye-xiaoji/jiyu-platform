import { commerceSlotMedia } from './commerceMedia'
import { forumCoverMedia } from './contentMedia'

const product = (name: string) => `/media/home/products/${name}.png`
const dynamic = (name: string) => `/media/home/dynamic/${name}.png`
const adminVector = (name: string) => `/media/admin/${name}.svg`

export const adminProductMedia = {
  slot: {
    'admin-product-thumb': product('roboarm-m2'),
  },
  rows: {
    'RA-M2-BASE': product('roboarm-m2'),
    'VC-01-STANDARD': forumCoverMedia['forum-article-cover-2'],
    'DX2-CAN': adminVector('drive-x2-controller'),
  },
} as const

export const adminContentMedia: Record<string, string> = {
  'admin-content-thumb-1': dynamic('roboarm-powered'),
  'admin-content-thumb-2': forumCoverMedia['forum-article-cover-1'],
  'admin-content-thumb-3': forumCoverMedia['forum-article-cover-2'],
}

export const adminMediaThumbnails: Record<string, string> = {
  'admin-media-thumb-1': commerceSlotMedia['product-hero'],
  'admin-media-thumb-2': dynamic('quadruped-tuning'),
  'admin-media-thumb-3': dynamic('shell-after'),
}

export const adminAiChartMedia: Record<string, string> = {
  'admin-ai-chart': adminVector('admin-ai-trend'),
}
