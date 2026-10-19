import type { CategoryView } from "@jiyu/shared";

// 展示分类独立于后端分类 ID；兼容已有扁平目录，不依赖原型运行时或演示商品。
export const catalogTaxonomy = [
  { name: "通用人形", aliases: ["人形机器人"], children: [] },
  {
    name: "机械生命",
    aliases: [],
    children: [
      { name: "四足机械狗", aliases: [] },
      { name: "双足/多足仿生", aliases: [] },
      { name: "仿生飞禽鱼类", aliases: ["仿生飞禽/鱼类", "仿生飞禽", "仿生鱼类"] },
    ],
  },
  {
    name: "配套组件",
    // 旧的「智能配件」只归入大类，不猜测其具体部件种类。
    aliases: ["智能配件"],
    children: [
      { name: "机械手/夹爪", aliases: ["机械手", "夹爪"] },
      { name: "机械臂", aliases: [] },
      { name: "关节电机", aliases: [] },
      { name: "减速器", aliases: [] },
      { name: "传感器", aliases: [] },
      { name: "控制器", aliases: [] },
    ],
  },
  {
    name: "灵动机甲",
    aliases: [],
    children: [
      { name: "无人机", aliases: [] },
      { name: "扫地机器人", aliases: [] },
      { name: "载人机甲", aliases: [] },
    ],
  },
] satisfies Array<{
  name: string;
  aliases: string[];
  children: Array<{ name: string; aliases: string[] }>;
}>;

function matchesName(categoryName: string, entry: { name: string; aliases: string[] }) {
  return categoryName === entry.name || entry.aliases.includes(categoryName);
}

export function findCatalogSelection(categories: CategoryView[], categoryId?: number) {
  const category = categories.find((item) => item.id === categoryId);
  if (!category) return undefined;
  for (const primary of catalogTaxonomy) {
    if (matchesName(category.name, primary)) return { primary: primary.name };
    const secondary = primary.children.find((item) => matchesName(category.name, item));
    if (secondary) return { primary: primary.name, secondary: secondary.name };
  }
  return undefined;
}

export function catalogCategoryIds(
  categories: CategoryView[],
  primaryName: string,
  secondaryName?: string,
) {
  const primary = catalogTaxonomy.find((item) => item.name === primaryName);
  if (!primary) return [];
  const entries = secondaryName
    ? primary.children.filter((item) => item.name === secondaryName)
    : [primary, ...primary.children];
  return categories
    .filter((category) => entries.some((entry) => matchesName(category.name, entry)))
    .map((category) => category.id);
}
