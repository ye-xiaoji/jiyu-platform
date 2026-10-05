const dynamic = (name: string) => `/media/home/dynamic/${name}.png`

export const communityPostMedia: Record<string, string[]> = {
  text: [],
  one: [dynamic('robot-grip')],
  two: [dynamic('quadruped-start'), dynamic('quadruped-turn')],
  three: [dynamic('drone-bench-1'), dynamic('drone-bench-2'), dynamic('drone-repair')],
  four: [dynamic('roboarm-parts'), dynamic('roboarm-wiring'), dynamic('roboarm-powered'), dynamic('roboarm-grip')],
  five: [dynamic('shell-before'), dynamic('shell-after')],
  six: [dynamic('quadruped-tuning')],
  'many-five': [dynamic('robot-grip'), dynamic('roboarm-parts'), dynamic('roboarm-wiring'), dynamic('roboarm-powered'), dynamic('roboarm-grip')],
  many: [dynamic('robot-grip'), dynamic('quadruped-start'), dynamic('quadruped-turn'), dynamic('drone-bench-1'), dynamic('drone-bench-2'), dynamic('drone-repair'), dynamic('roboarm-parts'), dynamic('roboarm-wiring'), dynamic('shell-after')],
  video: [dynamic('quadruped-turn')],
}

export const communityVideoPoster = communityPostMedia.video[0]

export const communityPublishMedia: Record<string, string> = {
  'community-publish-media-1': dynamic('roboarm-wiring'),
  'community-publish-media-2': dynamic('drone-bench-1'),
  'community-publish-media-3': dynamic('shell-before'),
}

export const forumCoverMedia: Record<string, string> = {
  'forum-article-cover-1': '/media/forum-article-cover-1.webp',
  'forum-article-cover-2': '/media/forum-article-cover-2.webp',
  'forum-article-cover-3': '/media/forum-article-cover-3.webp',
}

export const articleContentMedia: Record<string, string> = {
  'article-cover': '/media/forum-article-cover-1.webp',
  'article-inline-1': dynamic('roboarm-wiring'),
  'article-inline-2': dynamic('roboarm-parts'),
}

export const profileMedia: Record<string, string> = {
  'me-avatar': '/media/profile/me-avatar.svg',
}
