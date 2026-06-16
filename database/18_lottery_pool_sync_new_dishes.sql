USE eatnow;

-- 将 dish 表中已标记 is_join_lottery=1 但尚未进入 lottery_pool 的菜品补入抽签池
INSERT INTO lottery_pool (
  source_type,
  source_id,
  merchant_id,
  canteen_id,
  stall_id,
  category_id,
  title,
  price,
  score,
  cover_image_url,
  recommend_reason,
  weight,
  status
)
SELECT
  'DISH',
  d.id,
  d.merchant_id,
  d.canteen_id,
  d.stall_id,
  d.category_id,
  d.name,
  d.price,
  d.average_score,
  d.cover_image_url,
  NULL,
  100,
  CASE
    WHEN d.is_join_lottery = 1 AND d.status IN ('ON_SALE', 'SOLD_OUT') THEN 'ACTIVE'
    ELSE 'INACTIVE'
  END
FROM dish d
LEFT JOIN lottery_pool lp ON lp.source_type = 'DISH' AND lp.source_id = d.id
WHERE lp.id IS NULL;
