/** 火花：同一天你傳了、對方也傳了算一天，和 Android 的 Spark 一致。今天還沒互傳時是到昨天為止的天數。 */
export const SPARK_FROM = 3
export function sparkOf(sent, got, today) {
  const both = (d) => sent.includes(d) && got.includes(d)
  let d = both(today) ? today : today - 1
  let days = 0
  while (both(d)) { days++; d-- }
  const sentToday = sent.includes(today)
  const lit = both(today)
  const shown = days >= SPARK_FROM
  const hint = !shown ? (days ? `再連續互傳 ${SPARK_FROM - days} 天就會點亮` : `每天互傳一則，連續 ${SPARK_FROM} 天就會點亮`)
    : lit ? '今天續上了' : !sentToday ? '今天傳一則就能續' : '等對方回你就續上'
  return { days, lit, shown, hint }
}
