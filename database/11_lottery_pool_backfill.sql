USE eatnow;

-- Backfill lottery pool snapshots for dishes and posts that existed before
-- lottery pool synchronization was added to create/update flows.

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
ON DUPLICATE KEY UPDATE
  merchant_id = VALUES(merchant_id),
  canteen_id = VALUES(canteen_id),
  stall_id = VALUES(stall_id),
  category_id = VALUES(category_id),
  title = VALUES(title),
  price = VALUES(price),
  score = VALUES(score),
  cover_image_url = VALUES(cover_image_url),
  status = VALUES(status),
  updated_at = CURRENT_TIMESTAMP;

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
  'POST',
  sp.id,
  NULL,
  COALESCE(sp.canteen_id, st.canteen_id),
  sp.stall_id,
  sp.category_id,
  sp.dish_name,
  sp.price,
  sp.score,
  sp.cover_image_url,
  CONCAT('User post: ', sp.shop_name),
  100,
  CASE
    WHEN sp.is_join_lottery = 1 AND sp.status = 'PUBLISHED' THEN 'ACTIVE'
    ELSE 'INACTIVE'
  END
FROM student_post sp
LEFT JOIN stall st ON st.id = sp.stall_id
ON DUPLICATE KEY UPDATE
  canteen_id = VALUES(canteen_id),
  stall_id = VALUES(stall_id),
  category_id = VALUES(category_id),
  title = VALUES(title),
  price = VALUES(price),
  score = VALUES(score),
  cover_image_url = VALUES(cover_image_url),
  recommend_reason = VALUES(recommend_reason),
  status = VALUES(status),
  updated_at = CURRENT_TIMESTAMP;
