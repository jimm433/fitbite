// 手搖飲與外食估算。規則和 Android 版 core:domain 的 DrinkCalculator、EatOutEstimator 一致。

/** [名稱, 大杯正常冰的熱量, 蛋白質佔比, 脂肪佔比]，剩下的是碳水。 */
export const DRINKS = { TEA: ['純茶', 0], LEMON_TEA: ['檸檬茶', 35], FRUIT_TEA: ['水果茶', 90], YAKULT_GREEN: ['多多綠', 140], MILK_TEA: ['奶茶', 180, 0.04, 0.5], FRESH_MILK_TEA: ['鮮奶茶', 210, 0.2, 0.5] }
export const SUGARS = { NONE: ['無糖', 0], LIGHT: ['微糖', 0.3], HALF: ['半糖', 0.5], LESS: ['少糖', 0.7], FULL: ['全糖', 1] }
/** 冰塊越少，杯裡的飲料越多。 */
export const ICES = { NORMAL: ['正常冰', 1], LESS: ['少冰', 1.1], NONE: ['去冰', 1.2] }
export const SIZES = { MEDIUM: ['中杯', 500 / 700], LARGE: ['大杯', 1] }
export const TOPPINGS = { PEARL: ['珍珠', 150], TARO_BALL: ['芋圓', 120], PUDDING: ['布丁', 100, 0.12, 0.28], CREAM_CAP: ['奶蓋', 120, 0.06, 0.74], COCONUT_JELLY: ['椰果', 50], GRASS_JELLY: ['仙草', 30], ALOE: ['蘆薈', 30] }
const FULL_SUGAR = 192

export function drink({ base, sugar, ice, size, toppings }) {
  const [name, kcal, protein = 0, fat = 0] = DRINKS[base]
  const factor = SIZES[size][1] * ICES[ice][1]
  const extras = Object.keys(TOPPINGS).filter((k) => toppings.includes(k)).map((k) => TOPPINGS[k])
  const parts = [[kcal * factor, protein, fat], [FULL_SUGAR * SUGARS[sugar][1] * factor, 0, 0], ...extras.map(([, k, p = 0, f = 0]) => [k, p, f])]
  const sum = (f) => parts.reduce((s, p) => s + f(p), 0)
  return {
    name: `${extras.map(([n]) => n).join('')}${name}（${SIZES[size][0]}・${SUGARS[sugar][0]}・${ICES[ice][0]}）`,
    kcal: Math.round(sum(([k]) => k)), protein: sum(([k, p]) => k * p) / 4, carb: sum(([k, p, f]) => k * (1 - p - f)) / 4, fat: sum(([k, , f]) => k * f) / 9,
  }
}

/** 火鍋湯底：喝一碗湯的熱量。 */
export const SOUPS = { CLEAR: ['清湯／昆布', 20], TOMATO: ['番茄', 60], PICKLED: ['酸菜白肉', 80], SHACHA: ['石頭／沙茶', 120], MILK: ['牛奶', 120], SPICY: ['麻辣', 150] }
/** [mode] 是 { label, entryName, items: [[key, 名稱, 單位, 熱量, 蛋白質, 碳水, 脂肪]] }；[counts] 是各吃幾份。 */
export function eatOut(mode, counts, soup = 'CLEAR') {
  const hotpot = mode.label === '火鍋'
  const eaten = mode.items.filter(([key]) => counts[key] > 0)
  const sum = (i) => eaten.reduce((s, item) => s + counts[item[0]] * item[i], 0)
  const broth = hotpot ? (counts.soup ?? 0) * SOUPS[soup][1] : 0
  const head = hotpot ? `${mode.entryName}・${SOUPS[soup][0].split('／')[0]}` : mode.entryName
  const detail = eaten.slice(0, 4).map(([key, label, unit]) => `${label.split('（')[0]} ${counts[key]} ${unit}`).join('、')
  return { name: detail ? `${head}（${detail}${eaten.length > 4 ? '…' : ''}）` : head, kcal: sum(3) + broth, protein: sum(4), carb: sum(5), fat: sum(6) + broth / 9 }
}
