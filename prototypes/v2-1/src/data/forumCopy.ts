/**
 * 论坛的领域清单与空态文案。
 * 空态按“关键词没命中 / 「其他」为空 / 某个领域为空”三种情境给不同正文：
 * 领域名会写进标题，正文只描述该情境本身，避免把「其他」的收纳说明读进别的领域。
 */
export const forumDomains: string[] = ['机械设计与结构', '运动控制与标定', '嵌入式与驱动', '视觉与感知', 'ROS 与工具链', 'AI 算法与边缘部署', '硬件选型与采购', '项目实战与复盘']

export const forumCategories: string[] = ['全部领域', ...forumDomains, '其他']

export type ForumEmptyState = { title: string; body: string; action: string }

export function forumEmptyState(input: { search: string; category: string }): ForumEmptyState {
  if (input.search.trim()) {
    return { title: '没找到？换个词。', body: '换个更短的关键词，或者直接把问题写成帖子，让别人来答。', action: '去提问' }
  }
  if (input.category === '其他') {
    return { title: '「其他」还没有文章', body: '这里收那些还没归入固定技术方向的帖子：杂项调试、跨领域经验、暂时找不到归属的复盘。', action: '写一篇' }
  }
  return { title: `「${input.category}」还没有文章`, body: '你来写第一篇？这个领域还没人动笔，先占个位置。', action: '写一篇' }
}
