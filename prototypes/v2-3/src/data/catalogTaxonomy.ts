/**
 * 商城两级分类（一级命名由所有者拍板，见任务书 §十）。
 * 一级按采购视角分：整机（通用人形）／仿生整机（机械生命）／部件与模组（配套组件）／单功能整机（灵动机甲）；
 * 二级各按自己的维度细分（业务场景 / 仿生物种 / 部件种类 / 单一功能）。
 * 分类入口先行、不伪造商品：没有种子商品的分类照样可点，由页面给带下一步动作的空态。
 */
export const catalogPrimary: string[] = ['通用人形', '机械生命', '配套组件', '灵动机甲']

export const catalogSecondary: Record<string, string[]> = {
  通用人形: ['origin', '工业生产', '运动竞赛', '科研教育', '服务业', '家庭陪护'],
  机械生命: ['四足机械狗', '双足/多足仿生', '仿生飞禽鱼类'],
  配套组件: ['机械手/夹爪', '机械臂', '关节电机', '减速器', '传感器', '控制器'],
  灵动机甲: ['无人机', '扫地机器人', '载人机甲'],
}

/** 一级筛选条：全部 + 四个一级类 */
export const catalogFilters: string[] = ['全部', ...catalogPrimary]

/** 二级筛选条：全部 + 该类二级；只在选中某个一级后出现 */
export function secondaryFilters(primary: string): string[] {
  return ['全部', ...(catalogSecondary[primary] ?? [])]
}
