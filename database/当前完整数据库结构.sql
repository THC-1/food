create table category
(
    id         bigint unsigned auto_increment comment 'Primary key'
        primary key,
    name       varchar(64)                           not null comment 'Category name',
    type       varchar(32) default 'DISH'            not null comment 'DISH/POST/OTHER',
    sort_order int         default 0                 not null comment 'Sort order',
    status     varchar(16) default 'ACTIVE'          not null comment 'ACTIVE/INACTIVE',
    created_at datetime    default CURRENT_TIMESTAMP not null comment 'Creation time',
    updated_at datetime    default CURRENT_TIMESTAMP not null on update CURRENT_TIMESTAMP comment 'Update time',
    constraint uk_category_name_type
        unique (name, type)
)
    comment 'Category' charset = utf8mb4;

create index idx_category_status
    on category (status);

create table coupon_draw_pool
(
    id         bigint unsigned auto_increment comment 'Primary key'
        primary key,
    pool_name  varchar(128)                          not null comment 'Pool display name',
    status     varchar(16) default 'ACTIVE'          not null comment 'ACTIVE/INACTIVE',
    created_at datetime    default CURRENT_TIMESTAMP not null comment 'Creation time',
    updated_at datetime    default CURRENT_TIMESTAMP not null on update CURRENT_TIMESTAMP comment 'Update time',
    constraint uk_coupon_draw_pool_name
        unique (pool_name)
)
    comment 'Daily coupon draw pools' charset = utf8mb4;

create index idx_coupon_draw_pool_status
    on coupon_draw_pool (status);

create table lottery_rule
(
    id             bigint unsigned auto_increment comment 'Primary key'
        primary key,
    rule_name      varchar(128)                          not null comment 'Rule name',
    draw_mode      varchar(16)                           not null comment 'RANDOM/CONDITION/FAVORITE',
    student_ratio  decimal(5, 2)                         null comment 'Student post ratio',
    merchant_ratio decimal(5, 2)                         null comment 'Merchant dish ratio',
    min_score      decimal(3, 2)                         null comment 'Minimum score threshold',
    max_price      decimal(10, 2)                        null comment 'Maximum price threshold',
    is_default     tinyint(1)  default 0                 not null comment 'Whether default rule',
    status         varchar(16) default 'ACTIVE'          not null comment 'ACTIVE/INACTIVE',
    remark         varchar(255)                          null comment 'Remark',
    created_at     datetime    default CURRENT_TIMESTAMP not null comment 'Creation time',
    updated_at     datetime    default CURRENT_TIMESTAMP not null on update CURRENT_TIMESTAMP comment 'Update time',
    constraint uk_lottery_rule_name
        unique (rule_name)
)
    comment 'Lottery rules' charset = utf8mb4;

create index idx_lottery_rule_mode_status
    on lottery_rule (draw_mode, status);

create table school
(
    id          bigint unsigned auto_increment comment 'Primary key'
        primary key,
    name        varchar(128)                          not null comment 'School name',
    code        varchar(32)                           null comment 'School code',
    address     varchar(255)                          null comment 'School address',
    description varchar(255)                          null comment 'School description',
    status      varchar(16) default 'ACTIVE'          not null comment 'ACTIVE/DISABLED',
    created_at  datetime    default CURRENT_TIMESTAMP not null comment 'Creation time',
    updated_at  datetime    default CURRENT_TIMESTAMP not null on update CURRENT_TIMESTAMP comment 'Update time',
    constraint uk_school_code
        unique (code),
    constraint uk_school_name
        unique (name)
)
    comment 'School' charset = utf8mb4;

create table campus
(
    id          bigint unsigned auto_increment comment 'Primary key'
        primary key,
    school_id   bigint unsigned                       not null comment 'School ID',
    name        varchar(128)                          not null comment 'Campus name',
    address     varchar(255)                          null comment 'Campus address',
    description varchar(255)                          null comment 'Campus description',
    status      varchar(16) default 'ACTIVE'          not null comment 'ACTIVE/DISABLED',
    created_at  datetime    default CURRENT_TIMESTAMP not null comment 'Creation time',
    updated_at  datetime    default CURRENT_TIMESTAMP not null on update CURRENT_TIMESTAMP comment 'Update time',
    constraint uk_campus_school_name
        unique (school_id, name),
    constraint fk_campus_school
        foreign key (school_id) references school (id)
)
    comment 'Campus' charset = utf8mb4;

create index idx_campus_status
    on campus (status);

create table canteen
(
    id            bigint unsigned auto_increment comment 'Primary key'
        primary key,
    campus_id     bigint unsigned                         not null comment 'Campus ID',
    name          varchar(128)                            not null comment 'Business area name',
    type          varchar(32)                             not null comment 'CANTEEN/CAMPUS_SHOP/PERIPHERY_SHOP',
    location      varchar(255)                            null comment 'Location',
    description   varchar(255)                            null comment 'Description',
    opening_hours varchar(64)                             null comment 'Opening hours',
    contact_phone varchar(20)                             null comment 'Contact phone',
    average_score decimal(3, 2) default 0.00              not null comment 'Average score',
    status        varchar(16)   default 'OPEN'            not null comment 'OPEN/CLOSED/DISABLED',
    sort_order    int           default 0                 not null comment 'Sort order',
    created_at    datetime      default CURRENT_TIMESTAMP not null comment 'Creation time',
    updated_at    datetime      default CURRENT_TIMESTAMP not null on update CURRENT_TIMESTAMP comment 'Update time',
    constraint uk_canteen_campus_name
        unique (campus_id, name),
    constraint fk_canteen_campus
        foreign key (campus_id) references campus (id)
)
    comment 'Business area table, mapped by API as canteen' charset = utf8mb4;

create index idx_canteen_type_status
    on canteen (type, status);

create table stall
(
    id            bigint unsigned auto_increment comment 'Primary key'
        primary key,
    canteen_id    bigint unsigned                         not null comment 'Business area ID',
    name          varchar(128)                            not null comment 'Stall/store name',
    location      varchar(255)                            null comment 'Stall location',
    description   varchar(255)                            null comment 'Description',
    average_score decimal(3, 2) default 0.00              not null comment 'Average score',
    status        varchar(16)   default 'OPEN'            not null comment 'OPEN/CLOSED/DISABLED',
    sort_order    int           default 0                 not null comment 'Sort order',
    created_at    datetime      default CURRENT_TIMESTAMP not null comment 'Creation time',
    updated_at    datetime      default CURRENT_TIMESTAMP not null on update CURRENT_TIMESTAMP comment 'Update time',
    constraint uk_stall_canteen_name
        unique (canteen_id, name),
    constraint fk_stall_canteen
        foreign key (canteen_id) references canteen (id)
)
    comment 'Stall/store' charset = utf8mb4;

create index idx_stall_status
    on stall (status);

create table sys_role
(
    id          bigint unsigned auto_increment comment 'Primary key'
        primary key,
    role_code   varchar(32)                        not null comment 'Role code: STUDENT/MERCHANT/ADMIN',
    role_name   varchar(64)                        not null comment 'Role display name',
    description varchar(255)                       null comment 'Role description',
    created_at  datetime default CURRENT_TIMESTAMP not null comment 'Creation time',
    updated_at  datetime default CURRENT_TIMESTAMP not null on update CURRENT_TIMESTAMP comment 'Update time',
    constraint uk_sys_role_code
        unique (role_code)
)
    comment 'System roles' charset = utf8mb4;

create table sys_user
(
    id            bigint unsigned auto_increment comment 'Primary key'
        primary key,
    username      varchar(64)                           null comment 'Admin login username',
    password_hash varchar(255)                          null comment 'Encrypted password for admin login',
    wechat_openid varchar(128)                          null comment 'Wechat openid for student/merchant login',
    nickname      varchar(64)                           not null comment 'Nickname',
    avatar_url    varchar(255)                          null comment 'Avatar URL',
    phone         varchar(20)                           null comment 'Phone number',
    gender        varchar(16)                           null comment 'Gender',
    status        varchar(16) default 'ACTIVE'          not null comment 'ACTIVE/DISABLED',
    last_login_at datetime                              null comment 'Last login time',
    created_at    datetime    default CURRENT_TIMESTAMP not null comment 'Creation time',
    updated_at    datetime    default CURRENT_TIMESTAMP not null on update CURRENT_TIMESTAMP comment 'Update time',
    constraint uk_sys_user_phone
        unique (phone),
    constraint uk_sys_user_username
        unique (username),
    constraint uk_sys_user_wechat_openid
        unique (wechat_openid)
)
    comment 'Unified user table for students, merchants and admins' charset = utf8mb4;

create table favorite
(
    id          bigint unsigned auto_increment comment 'Primary key'
        primary key,
    user_id     bigint unsigned                    not null comment 'Student user ID',
    target_type varchar(16)                        not null comment 'DISH/POST',
    target_id   bigint unsigned                    not null comment 'Target ID',
    created_at  datetime default CURRENT_TIMESTAMP not null comment 'Creation time',
    constraint uk_favorite_user_target
        unique (user_id, target_type, target_id),
    constraint fk_favorite_user
        foreign key (user_id) references sys_user (id)
)
    comment 'Favorite records' charset = utf8mb4;

create index idx_favorite_target
    on favorite (target_type, target_id);

create table lottery_record
(
    id             bigint unsigned auto_increment comment 'Primary key'
        primary key,
    user_id        bigint unsigned                       not null comment 'Student user ID',
    rule_id        bigint unsigned                       null comment 'Lottery rule ID',
    draw_mode      varchar(16)                           not null comment 'RANDOM/CONDITION/FAVORITE',
    source_type    varchar(16)                           not null comment 'DISH/POST',
    source_id      bigint unsigned                       not null comment 'Lottery result source ID',
    snapshot_title varchar(128)                          not null comment 'Result title snapshot',
    snapshot_price decimal(10, 2)                        null comment 'Result price snapshot',
    snapshot_score decimal(3, 2)                         null comment 'Result score snapshot',
    condition_json json                                  null comment 'Draw condition payload',
    result_action  varchar(16) default 'NONE'            not null comment 'NONE/ACCEPT/SKIP/FAVORITE',
    action_at      datetime                              null comment 'Action time',
    created_at     datetime    default CURRENT_TIMESTAMP not null comment 'Creation time',
    updated_at     datetime    default CURRENT_TIMESTAMP not null on update CURRENT_TIMESTAMP comment 'Update time',
    constraint fk_lottery_record_rule
        foreign key (rule_id) references lottery_rule (id),
    constraint fk_lottery_record_user
        foreign key (user_id) references sys_user (id)
)
    comment 'Lottery records' charset = utf8mb4;

create table lottery_candidate
(
    id          bigint unsigned auto_increment comment 'Primary key'
        primary key,
    record_id   bigint unsigned                      not null comment 'Lottery record ID',
    source_type varchar(16)                          not null comment 'DISH/POST',
    source_id   bigint unsigned                      not null comment 'Candidate source ID',
    title       varchar(128)                         not null comment 'Candidate title',
    price       decimal(10, 2)                       null comment 'Candidate price snapshot',
    score       decimal(3, 2)                        null comment 'Candidate score snapshot',
    sort_order  int        default 0                 not null comment 'Display order',
    is_selected tinyint(1) default 0                 not null comment 'Whether selected result',
    created_at  datetime   default CURRENT_TIMESTAMP not null comment 'Creation time',
    constraint fk_lottery_candidate_record
        foreign key (record_id) references lottery_record (id)
)
    comment 'Lottery candidate list' charset = utf8mb4;

create index idx_lottery_candidate_record_id
    on lottery_candidate (record_id);

create index idx_lottery_record_rule_id
    on lottery_record (rule_id);

create index idx_lottery_record_source
    on lottery_record (source_type, source_id);

create index idx_lottery_record_user_created_at
    on lottery_record (user_id, created_at);

create table merchant
(
    id             bigint unsigned auto_increment comment 'Primary key'
        primary key,
    user_id        bigint unsigned                         not null comment 'Merchant user ID',
    stall_id       bigint unsigned                         not null comment 'Bound stall ID',
    name           varchar(128)                            not null comment 'Merchant name',
    description    varchar(500)                            null comment 'Merchant description',
    logo_url       varchar(255)                            null comment 'Logo URL',
    contact_phone  varchar(20)                             null comment 'Contact phone',
    business_hours varchar(64)                             null comment 'Business hours',
    apply_status   varchar(16)   default 'PENDING'         not null comment 'PENDING/APPROVED/REJECTED',
    status         varchar(16)   default 'PENDING'         not null comment 'PENDING/OPEN/CLOSED/DISABLED',
    reject_reason  varchar(255)                            null comment 'Reject reason',
    favorite_count int unsigned  default '0'               not null comment 'Merchant favorite count',
    review_count   int unsigned  default '0'               not null comment 'Merchant review count',
    average_score  decimal(3, 2) default 0.00              not null comment 'Merchant average score',
    approved_by    bigint unsigned                         null comment 'Admin user ID',
    approved_at    datetime                                null comment 'Approve time',
    created_at     datetime      default CURRENT_TIMESTAMP not null comment 'Creation time',
    updated_at     datetime      default CURRENT_TIMESTAMP not null on update CURRENT_TIMESTAMP comment 'Update time',
    constraint uk_merchant_stall_id
        unique (stall_id),
    constraint uk_merchant_user_id
        unique (user_id),
    constraint fk_merchant_approved_by
        foreign key (approved_by) references sys_user (id),
    constraint fk_merchant_stall
        foreign key (stall_id) references stall (id),
    constraint fk_merchant_user
        foreign key (user_id) references sys_user (id)
)
    comment 'Merchant profile and application data' charset = utf8mb4;

create table dish
(
    id              bigint unsigned auto_increment comment 'Primary key'
        primary key,
    merchant_id     bigint unsigned                         not null comment 'Merchant ID',
    canteen_id      bigint unsigned                         not null comment 'Business area ID',
    stall_id        bigint unsigned                         not null comment 'Stall ID',
    category_id     bigint unsigned                         null comment 'Category ID',
    name            varchar(128)                            not null comment 'Dish name',
    description     varchar(500)                            null comment 'Dish description',
    price           decimal(10, 2)                          not null comment 'Dish price',
    cover_image_url varchar(255)                            null comment 'Cover image URL',
    average_score   decimal(3, 2) default 0.00              not null comment 'Overall average score',
    taste_score     decimal(3, 2) default 0.00              not null comment 'Taste average score',
    portion_score   decimal(3, 2) default 0.00              not null comment 'Portion average score',
    value_score     decimal(3, 2) default 0.00              not null comment 'Value average score',
    status          varchar(16)   default 'PENDING'         not null comment 'PENDING/ON_SALE/SOLD_OUT/OFF_SHELF',
    is_join_lottery tinyint(1)    default 1                 not null comment 'Whether join lottery',
    view_count      int unsigned  default '0'               not null comment 'View count',
    favorite_count  int unsigned  default '0'               not null comment 'Favorite count',
    review_count    int unsigned  default '0'               not null comment 'Review count',
    created_at      datetime      default CURRENT_TIMESTAMP not null comment 'Creation time',
    updated_at      datetime      default CURRENT_TIMESTAMP not null on update CURRENT_TIMESTAMP comment 'Update time',
    constraint uk_dish_merchant_name
        unique (merchant_id, name),
    constraint fk_dish_canteen
        foreign key (canteen_id) references canteen (id),
    constraint fk_dish_category
        foreign key (category_id) references category (id),
    constraint fk_dish_merchant
        foreign key (merchant_id) references merchant (id),
    constraint fk_dish_stall
        foreign key (stall_id) references stall (id)
)
    comment 'Dish' charset = utf8mb4;

create table coupon_template
(
    id                bigint unsigned auto_increment comment 'Primary key'
        primary key,
    template_name     varchar(128)                             not null comment 'Coupon template display name',
    discount_type     varchar(16)                              not null comment 'AMOUNT/PERCENT',
    threshold_amount  decimal(10, 2) default 0.00              not null comment 'Minimum order amount',
    discount_amount   decimal(10, 2)                           null comment 'Fixed discount amount',
    discount_rate     decimal(5, 2)                            null comment 'Percent discount rate',
    scope_type        varchar(16)    default 'ALL'             not null comment 'ALL/MERCHANT/DISH',
    scope_merchant_id bigint unsigned                          null comment 'Merchant scope ID',
    scope_dish_id     bigint unsigned                          null comment 'Dish scope ID',
    valid_days        int            default 7                 not null comment 'Validity days after issuance',
    status            varchar(16)    default 'ACTIVE'          not null comment 'ACTIVE/INACTIVE',
    created_at        datetime       default CURRENT_TIMESTAMP not null comment 'Creation time',
    updated_at        datetime       default CURRENT_TIMESTAMP not null on update CURRENT_TIMESTAMP comment 'Update time',
    constraint fk_coupon_template_dish
        foreign key (scope_dish_id) references dish (id),
    constraint fk_coupon_template_merchant
        foreign key (scope_merchant_id) references merchant (id)
)
    comment 'Coupon rule templates' charset = utf8mb4;

create table coupon_draw_pool_item
(
    id                 bigint unsigned auto_increment comment 'Primary key'
        primary key,
    pool_id            bigint unsigned                       not null comment 'Pool ID',
    result_type        varchar(32)                           not null comment 'COUPON/POINT_COMPENSATION',
    coupon_template_id bigint unsigned                       null comment 'Coupon template ID for prize result',
    point_amount       int         default 0                 not null comment 'Point amount for compensation result',
    weight             int                                   not null comment 'Draw weight',
    remaining_stock    int                                   null comment 'Null means unlimited stock',
    status             varchar(16) default 'ACTIVE'          not null comment 'ACTIVE/INACTIVE',
    sort_order         int         default 0                 not null comment 'Display order',
    created_at         datetime    default CURRENT_TIMESTAMP not null comment 'Creation time',
    updated_at         datetime    default CURRENT_TIMESTAMP not null on update CURRENT_TIMESTAMP comment 'Update time',
    constraint fk_coupon_draw_item_pool
        foreign key (pool_id) references coupon_draw_pool (id),
    constraint fk_coupon_draw_item_template
        foreign key (coupon_template_id) references coupon_template (id)
)
    comment 'Weighted coupon draw pool items' charset = utf8mb4;

create index idx_coupon_draw_item_pool_status
    on coupon_draw_pool_item (pool_id, status, sort_order);

create table coupon_exchange_item
(
    id                 bigint unsigned auto_increment comment 'Primary key'
        primary key,
    coupon_template_id bigint unsigned                       not null comment 'Redeemable coupon template ID',
    point_cost         int                                   not null comment 'Point cost',
    remaining_stock    int                                   null comment 'Null means unlimited stock',
    status             varchar(16) default 'ACTIVE'          not null comment 'ACTIVE/INACTIVE',
    sort_order         int         default 0                 not null comment 'Display order',
    created_at         datetime    default CURRENT_TIMESTAMP not null comment 'Creation time',
    updated_at         datetime    default CURRENT_TIMESTAMP not null on update CURRENT_TIMESTAMP comment 'Update time',
    constraint fk_coupon_exchange_template
        foreign key (coupon_template_id) references coupon_template (id)
)
    comment 'Coupon point exchange shelf' charset = utf8mb4;

create index idx_coupon_exchange_item_status
    on coupon_exchange_item (status, sort_order);

create index idx_coupon_template_status
    on coupon_template (status);

create index idx_dish_canteen
    on dish (canteen_id);

create index idx_dish_category
    on dish (category_id);

create index idx_dish_stall
    on dish (stall_id);

create index idx_dish_status_score
    on dish (status, average_score);

create table dish_image
(
    id         bigint unsigned auto_increment comment 'Primary key'
        primary key,
    dish_id    bigint unsigned                      not null comment 'Dish ID',
    image_url  varchar(255)                         not null comment 'Image URL',
    sort_order int        default 0                 not null comment 'Sort order',
    is_cover   tinyint(1) default 0                 not null comment 'Whether cover image',
    created_at datetime   default CURRENT_TIMESTAMP not null comment 'Creation time',
    constraint fk_dish_image_dish
        foreign key (dish_id) references dish (id)
)
    comment 'Dish images' charset = utf8mb4;

create index idx_dish_image_dish_id
    on dish_image (dish_id);

create table eat_list
(
    id                       bigint unsigned auto_increment comment 'Primary key'
        primary key,
    user_id                  bigint unsigned                       not null comment 'Student user ID',
    dish_id                  bigint unsigned                       not null comment 'Dish ID',
    status                   varchar(16) default 'WANT_TO_EAT'     not null comment 'WANT_TO_EAT/EATEN/CANCELLED',
    source_lottery_record_id bigint unsigned                       null comment 'Source lottery record ID',
    note                     varchar(255)                          null comment 'Memo',
    created_at               datetime    default CURRENT_TIMESTAMP not null comment 'Creation time',
    eaten_at                 datetime                              null comment 'Eat time',
    updated_at               datetime    default CURRENT_TIMESTAMP not null on update CURRENT_TIMESTAMP comment 'Update time',
    constraint uk_eat_list_user_dish
        unique (user_id, dish_id),
    constraint fk_eat_list_dish
        foreign key (dish_id) references dish (id),
    constraint fk_eat_list_user
        foreign key (user_id) references sys_user (id)
)
    comment 'Want-to-eat list' charset = utf8mb4;

create index idx_eat_list_lottery_record_id
    on eat_list (source_lottery_record_id);

create index idx_eat_list_status
    on eat_list (status);

create table feedback
(
    id            bigint unsigned auto_increment comment 'Primary key'
        primary key,
    user_id       bigint unsigned                       not null comment 'Student user ID',
    merchant_id   bigint unsigned                       not null comment 'Merchant ID',
    dish_id       bigint unsigned                       not null comment 'Dish ID',
    target_type   varchar(16) default 'DISH'            not null comment 'API target type, current value DISH',
    feedback_type varchar(32)                           not null comment 'TASTE/PORTION/PRICE/SERVICE/HYGIENE/OTHER',
    content       text                                  not null comment 'Feedback content',
    status        varchar(16) default 'PENDING'         not null comment 'PENDING/VIEWED/ACCEPTED/IMPROVED/REJECTED',
    reply_content varchar(500)                          null comment 'Merchant reply content',
    replied_by    bigint unsigned                       null comment 'Reply user ID',
    replied_at    datetime                              null comment 'Reply time',
    created_at    datetime    default CURRENT_TIMESTAMP not null comment 'Creation time',
    updated_at    datetime    default CURRENT_TIMESTAMP not null on update CURRENT_TIMESTAMP comment 'Update time',
    constraint fk_feedback_dish
        foreign key (dish_id) references dish (id),
    constraint fk_feedback_merchant
        foreign key (merchant_id) references merchant (id),
    constraint fk_feedback_replied_by
        foreign key (replied_by) references sys_user (id),
    constraint fk_feedback_user
        foreign key (user_id) references sys_user (id)
)
    comment 'Merchant feedback' charset = utf8mb4;

create index idx_feedback_dish_id
    on feedback (dish_id);

create index idx_feedback_merchant_status
    on feedback (merchant_id, status);

create index idx_feedback_type
    on feedback (feedback_type);

create table lottery_pool
(
    id               bigint unsigned auto_increment comment 'Primary key'
        primary key,
    source_type      varchar(16)                           not null comment 'DISH/POST',
    source_id        bigint unsigned                       not null comment 'Source ID',
    merchant_id      bigint unsigned                       null comment 'Merchant ID',
    canteen_id       bigint unsigned                       null comment 'Business area ID',
    stall_id         bigint unsigned                       null comment 'Stall ID',
    category_id      bigint unsigned                       null comment 'Category ID',
    title            varchar(128)                          not null comment 'Display title',
    price            decimal(10, 2)                        null comment 'Price snapshot',
    score            decimal(3, 2)                         null comment 'Score snapshot',
    cover_image_url  varchar(255)                          null comment 'Cover image URL',
    recommend_reason varchar(255)                          null comment 'Recommendation reason',
    weight           int         default 100               not null comment 'Lottery weight',
    status           varchar(16) default 'ACTIVE'          not null comment 'ACTIVE/INACTIVE',
    created_at       datetime    default CURRENT_TIMESTAMP not null comment 'Creation time',
    updated_at       datetime    default CURRENT_TIMESTAMP not null on update CURRENT_TIMESTAMP comment 'Update time',
    constraint uk_lottery_pool_source
        unique (source_type, source_id),
    constraint fk_lottery_pool_canteen
        foreign key (canteen_id) references canteen (id),
    constraint fk_lottery_pool_category
        foreign key (category_id) references category (id),
    constraint fk_lottery_pool_merchant
        foreign key (merchant_id) references merchant (id),
    constraint fk_lottery_pool_stall
        foreign key (stall_id) references stall (id)
)
    comment 'Unified lottery pool' charset = utf8mb4;

create index idx_lottery_pool_canteen_id
    on lottery_pool (canteen_id);

create index idx_lottery_pool_category_id
    on lottery_pool (category_id);

create index idx_lottery_pool_status_weight
    on lottery_pool (status, weight);

create index idx_merchant_apply_status
    on merchant (apply_status);

create index idx_merchant_status
    on merchant (status);

create table merchant_improvement_record
(
    id                 bigint unsigned auto_increment comment 'Primary key'
        primary key,
    merchant_id        bigint unsigned                       not null comment 'Merchant ID',
    dish_id            bigint unsigned                       null comment 'Dish ID',
    feedback_id        bigint unsigned                       null comment 'Feedback ID',
    title              varchar(128)                          not null comment 'Improvement title',
    content            text                                  not null comment 'Improvement content',
    before_description varchar(255)                          null comment 'Before improvement description',
    after_description  varchar(255)                          null comment 'After improvement description',
    status             varchar(16) default 'PUBLISHED'       not null comment 'DRAFT/PUBLISHED/ARCHIVED',
    is_public          tinyint(1)  default 1                 not null comment 'Whether visible to students',
    created_at         datetime    default CURRENT_TIMESTAMP not null comment 'Creation time',
    updated_at         datetime    default CURRENT_TIMESTAMP not null on update CURRENT_TIMESTAMP comment 'Update time',
    constraint fk_improvement_dish
        foreign key (dish_id) references dish (id),
    constraint fk_improvement_feedback
        foreign key (feedback_id) references feedback (id),
    constraint fk_improvement_merchant
        foreign key (merchant_id) references merchant (id)
)
    comment 'Merchant improvement records' charset = utf8mb4;

create index idx_improvement_dish_id
    on merchant_improvement_record (dish_id);

create index idx_improvement_feedback_id
    on merchant_improvement_record (feedback_id);

create index idx_improvement_merchant_id
    on merchant_improvement_record (merchant_id);

create table merchant_recommendation
(
    id               bigint unsigned auto_increment comment 'Primary key'
        primary key,
    merchant_id      bigint unsigned                        not null comment 'Merchant ID',
    dish_id          bigint unsigned                        not null comment 'Dish ID',
    title            varchar(128)                           not null comment 'Recommendation title',
    recommend_reason varchar(500)                           null comment 'Recommendation reason',
    recommend_type   varchar(32)                            not null comment 'TODAY/NEW/SPECIAL/VALUE/SIGNATURE',
    start_time       datetime                               not null comment 'Start time',
    end_time         datetime                               not null comment 'End time',
    status           varchar(16)  default 'ACTIVE'          not null comment 'ACTIVE/EXPIRED/CANCELLED',
    is_top           tinyint(1)   default 0                 not null comment 'Whether pinned',
    click_count      int unsigned default '0'               not null comment 'Click count',
    created_at       datetime     default CURRENT_TIMESTAMP not null comment 'Creation time',
    updated_at       datetime     default CURRENT_TIMESTAMP not null on update CURRENT_TIMESTAMP comment 'Update time',
    constraint fk_merchant_recommendation_dish
        foreign key (dish_id) references dish (id),
    constraint fk_merchant_recommendation_merchant
        foreign key (merchant_id) references merchant (id)
)
    comment 'Merchant recommendation' charset = utf8mb4;

create index idx_merchant_recommendation_dish
    on merchant_recommendation (dish_id);

create index idx_merchant_recommendation_merchant
    on merchant_recommendation (merchant_id);

create index idx_merchant_recommendation_type_status
    on merchant_recommendation (recommend_type, status);

create table merchant_settlement_account
(
    id                   bigint unsigned auto_increment comment 'Primary key'
        primary key,
    merchant_id          bigint unsigned                          not null comment 'Merchant ID',
    available_balance    decimal(10, 2) default 0.00              not null comment 'Available settlement balance',
    total_settled_amount decimal(10, 2) default 0.00              not null comment 'Lifetime settled order amount',
    created_at           datetime       default CURRENT_TIMESTAMP not null comment 'Creation time',
    updated_at           datetime       default CURRENT_TIMESTAMP not null on update CURRENT_TIMESTAMP comment 'Update time',
    constraint uk_merchant_settlement_account_merchant
        unique (merchant_id),
    constraint fk_merchant_settlement_account_merchant
        foreign key (merchant_id) references merchant (id)
)
    comment 'Merchant settlement balance account' charset = utf8mb4;

create table merchant_settlement_ledger
(
    id              bigint unsigned auto_increment comment 'Primary key'
        primary key,
    merchant_id     bigint unsigned                       not null comment 'Merchant ID',
    order_id        bigint unsigned                       not null comment 'Source meal order ID',
    transaction_no  varchar(64) default ''                not null,
    settlement_type varchar(32) default 'ORDER_COMPLETED' not null comment 'ORDER_COMPLETED',
    amount          decimal(10, 2)                        not null comment 'Settlement amount',
    balance_after   decimal(10, 2)                        not null comment 'Merchant balance after settlement',
    settled_at      datetime                              not null comment 'Settlement time',
    created_at      datetime    default CURRENT_TIMESTAMP not null comment 'Creation time',
    constraint uk_merchant_settlement_ledger_order_txn
        unique (order_id, transaction_no),
    constraint fk_merchant_settlement_ledger_merchant
        foreign key (merchant_id) references merchant (id)
)
    comment 'Merchant settlement ledger' charset = utf8mb4;

create index idx_merchant_settlement_ledger_merchant_time
    on merchant_settlement_ledger (merchant_id, settled_at);

create table point_account
(
    id         bigint unsigned auto_increment comment 'Primary key'
        primary key,
    user_id    bigint unsigned                    not null comment 'User ID',
    balance    int      default 0                 not null comment 'Current point balance',
    created_at datetime default CURRENT_TIMESTAMP not null comment 'Creation time',
    updated_at datetime default CURRENT_TIMESTAMP not null on update CURRENT_TIMESTAMP comment 'Update time',
    constraint uk_point_account_user
        unique (user_id),
    constraint fk_point_account_user
        foreign key (user_id) references sys_user (id)
)
    comment 'User point balance' charset = utf8mb4;

create table point_ledger
(
    id            bigint unsigned auto_increment comment 'Primary key'
        primary key,
    user_id       bigint unsigned                    not null comment 'User ID',
    change_amount int                                not null comment 'Signed point change',
    balance_after int                                not null comment 'Balance after this change',
    source_type   varchar(32)                        not null comment 'COUPON_DRAW_MISS/COUPON_EXCHANGE/etc.',
    source_id     bigint unsigned                    null comment 'Source record ID',
    remark        varchar(255)                       null comment 'Ledger note',
    created_at    datetime default CURRENT_TIMESTAMP not null comment 'Creation time',
    constraint fk_point_ledger_user
        foreign key (user_id) references sys_user (id)
)
    comment 'Point balance ledger' charset = utf8mb4;

create index idx_point_ledger_user_created_at
    on point_ledger (user_id, created_at);

create table review
(
    id            bigint unsigned auto_increment comment 'Primary key'
        primary key,
    user_id       bigint unsigned                        not null comment 'Student user ID',
    dish_id       bigint unsigned                        not null comment 'Dish ID',
    target_type   varchar(16)  default 'DISH'            not null comment 'API target type, current value DISH',
    overall_score decimal(3, 2)                          not null comment 'Overall score',
    taste_score   decimal(3, 2)                          not null comment 'Taste score',
    portion_score decimal(3, 2)                          not null comment 'Portion score',
    value_score   decimal(3, 2)                          not null comment 'Value score',
    content       text                                   null comment 'Review content',
    is_anonymous  tinyint(1)   default 0                 not null comment 'Whether anonymous',
    like_count    int unsigned default '0'               not null comment 'Like count',
    status        varchar(16)  default 'VISIBLE'         not null comment 'VISIBLE/HIDDEN/DELETED',
    created_at    datetime     default CURRENT_TIMESTAMP not null comment 'Creation time',
    updated_at    datetime     default CURRENT_TIMESTAMP not null on update CURRENT_TIMESTAMP comment 'Update time',
    constraint uk_review_user_dish
        unique (user_id, dish_id),
    constraint fk_review_dish
        foreign key (dish_id) references dish (id),
    constraint fk_review_user
        foreign key (user_id) references sys_user (id)
)
    comment 'Dish reviews' charset = utf8mb4;

create index idx_review_dish_created_at
    on review (dish_id, created_at);

create index idx_review_dish_score
    on review (dish_id, overall_score);

create index idx_review_status
    on review (status);

create table review_image
(
    id         bigint unsigned auto_increment comment 'Primary key'
        primary key,
    review_id  bigint unsigned                    not null comment 'Review ID',
    image_url  varchar(255)                       not null comment 'Image URL',
    sort_order int      default 0                 not null comment 'Sort order',
    created_at datetime default CURRENT_TIMESTAMP not null comment 'Creation time',
    constraint fk_review_image_review
        foreign key (review_id) references review (id)
)
    comment 'Review images' charset = utf8mb4;

create index idx_review_image_review_id
    on review_image (review_id);

create table review_like
(
    id         bigint unsigned auto_increment comment 'Primary key'
        primary key,
    review_id  bigint unsigned                    not null comment 'Review ID',
    user_id    bigint unsigned                    not null comment 'Liker user ID',
    created_at datetime default CURRENT_TIMESTAMP not null comment 'Creation time',
    constraint uk_review_like
        unique (review_id, user_id),
    constraint fk_review_like_review
        foreign key (review_id) references review (id),
    constraint fk_review_like_user
        foreign key (user_id) references sys_user (id)
)
    comment 'Review likes' charset = utf8mb4;

create index idx_review_like_user_id
    on review_like (user_id);

create table student_post
(
    id              bigint unsigned auto_increment comment 'Primary key'
        primary key,
    user_id         bigint unsigned                        not null comment 'Student user ID',
    canteen_id      bigint unsigned                        null comment 'Business area ID',
    stall_id        bigint unsigned                        null comment 'Stall ID',
    category_id     bigint unsigned                        null comment 'Category ID',
    title           varchar(128)                           not null comment 'Post title',
    dish_name       varchar(128)                           not null comment 'Shared dish/food name',
    shop_name       varchar(128) default ''                not null comment 'User entered shop/stall name',
    content         text                                   not null comment 'Post content',
    price           decimal(10, 2)                         null comment 'Dish price snapshot',
    score           decimal(3, 2)                          null comment 'Dish score snapshot',
    is_join_lottery tinyint(1)   default 0                 not null comment 'Whether join lottery pool',
    cover_image_url varchar(255)                           null comment 'Cover image URL',
    status          varchar(16)  default 'PUBLISHED'       not null comment 'PUBLISHED/HIDDEN/DELETED',
    view_count      int unsigned default '0'               not null comment 'View count',
    like_count      int unsigned default '0'               not null comment 'Like count',
    favorite_count  int unsigned default '0'               not null comment 'Favorite count',
    comment_count   int unsigned default '0'               not null comment 'Comment count',
    created_at      datetime     default CURRENT_TIMESTAMP not null comment 'Creation time',
    updated_at      datetime     default CURRENT_TIMESTAMP not null on update CURRENT_TIMESTAMP comment 'Update time',
    constraint fk_student_post_canteen
        foreign key (canteen_id) references canteen (id),
    constraint fk_student_post_category
        foreign key (category_id) references category (id),
    constraint fk_student_post_stall
        foreign key (stall_id) references stall (id),
    constraint fk_student_post_user
        foreign key (user_id) references sys_user (id)
)
    comment 'Student post/share' charset = utf8mb4;

create index idx_student_post_canteen_id
    on student_post (canteen_id);

create index idx_student_post_category_id
    on student_post (category_id);

create index idx_student_post_stall_id
    on student_post (stall_id);

create index idx_student_post_status
    on student_post (status);

create index idx_student_post_user_id
    on student_post (user_id);

create table student_post_image
(
    id         bigint unsigned auto_increment comment 'Primary key'
        primary key,
    post_id    bigint unsigned                    not null comment 'Post ID',
    image_url  varchar(255)                       not null comment 'Image URL',
    sort_order int      default 0                 not null comment 'Sort order',
    created_at datetime default CURRENT_TIMESTAMP not null comment 'Creation time',
    constraint fk_student_post_image_post
        foreign key (post_id) references student_post (id)
)
    comment 'Student post images' charset = utf8mb4;

create index idx_student_post_image_post_id
    on student_post_image (post_id);

create table student_post_like
(
    id         bigint unsigned auto_increment comment 'Primary key'
        primary key,
    post_id    bigint unsigned                    not null comment 'Post ID',
    user_id    bigint unsigned                    not null comment 'User ID',
    created_at datetime default CURRENT_TIMESTAMP not null comment 'Creation time',
    constraint uk_student_post_like
        unique (post_id, user_id),
    constraint fk_student_post_like_post
        foreign key (post_id) references student_post (id),
    constraint fk_student_post_like_user
        foreign key (user_id) references sys_user (id)
)
    comment 'Student post likes' charset = utf8mb4;

create index idx_student_post_like_user_id
    on student_post_like (user_id);

create table student_profile
(
    id         bigint unsigned auto_increment comment 'Primary key'
        primary key,
    user_id    bigint unsigned                    not null comment 'Student user ID',
    campus_id  bigint unsigned                    null comment 'Campus ID',
    student_no varchar(32)                        null comment 'Student number',
    grade      varchar(32)                        null comment 'Grade',
    major      varchar(64)                        null comment 'Major',
    bio        varchar(255)                       null comment 'Student bio',
    created_at datetime default CURRENT_TIMESTAMP not null comment 'Creation time',
    updated_at datetime default CURRENT_TIMESTAMP not null on update CURRENT_TIMESTAMP comment 'Update time',
    constraint uk_student_profile_student_no
        unique (student_no),
    constraint uk_student_profile_user_id
        unique (user_id),
    constraint fk_student_profile_user
        foreign key (user_id) references sys_user (id)
)
    comment 'Student profile' charset = utf8mb4;

create index idx_student_profile_campus_id
    on student_profile (campus_id);

create index idx_sys_user_status
    on sys_user (status);

create table sys_user_role
(
    id         bigint unsigned auto_increment comment 'Primary key'
        primary key,
    user_id    bigint unsigned                    not null comment 'User ID',
    role_id    bigint unsigned                    not null comment 'Role ID',
    created_at datetime default CURRENT_TIMESTAMP not null comment 'Creation time',
    constraint uk_sys_user_role
        unique (user_id, role_id),
    constraint fk_sys_user_role_role
        foreign key (role_id) references sys_role (id),
    constraint fk_sys_user_role_user
        foreign key (user_id) references sys_user (id)
)
    comment 'User and role relation' charset = utf8mb4;

create index idx_sys_user_role_role_id
    on sys_user_role (role_id);

create table tag
(
    id         bigint unsigned auto_increment comment 'Primary key'
        primary key,
    name       varchar(64)                           not null comment 'Tag name',
    type       varchar(32)                           not null comment 'TASTE/FEATURE/SCENE/etc.',
    sort_order int         default 0                 not null comment 'Sort order',
    status     varchar(16) default 'ACTIVE'          not null comment 'ACTIVE/INACTIVE',
    created_at datetime    default CURRENT_TIMESTAMP not null comment 'Creation time',
    updated_at datetime    default CURRENT_TIMESTAMP not null on update CURRENT_TIMESTAMP comment 'Update time',
    constraint uk_tag_name_type
        unique (name, type)
)
    comment 'Tag' charset = utf8mb4;

create table dish_tag
(
    id         bigint unsigned auto_increment comment 'Primary key'
        primary key,
    dish_id    bigint unsigned                    not null comment 'Dish ID',
    tag_id     bigint unsigned                    not null comment 'Tag ID',
    created_at datetime default CURRENT_TIMESTAMP not null comment 'Creation time',
    constraint uk_dish_tag
        unique (dish_id, tag_id),
    constraint fk_dish_tag_dish
        foreign key (dish_id) references dish (id),
    constraint fk_dish_tag_tag
        foreign key (tag_id) references tag (id)
)
    comment 'Dish and tag relation' charset = utf8mb4;

create index idx_dish_tag_tag_id
    on dish_tag (tag_id);

create table student_post_tag
(
    id         bigint unsigned auto_increment comment 'Primary key'
        primary key,
    post_id    bigint unsigned                    not null comment 'Post ID',
    tag_id     bigint unsigned                    not null comment 'Tag ID',
    created_at datetime default CURRENT_TIMESTAMP not null comment 'Creation time',
    constraint uk_student_post_tag
        unique (post_id, tag_id),
    constraint fk_student_post_tag_post
        foreign key (post_id) references student_post (id),
    constraint fk_student_post_tag_tag
        foreign key (tag_id) references tag (id)
)
    comment 'Student post and tag relation' charset = utf8mb4;

create index idx_student_post_tag_tag_id
    on student_post_tag (tag_id);

create index idx_tag_status
    on tag (status);

create table user_activity_log
(
    id            bigint unsigned auto_increment comment 'Primary key'
        primary key,
    user_id       bigint unsigned                    not null comment 'User ID',
    activity_type varchar(32)                        not null comment 'LOGIN/VIEW_DISH/FAVORITE/REVIEW/LOTTERY/etc.',
    target_type   varchar(32)                        null comment 'Target type',
    target_id     bigint unsigned                    null comment 'Target ID',
    extra_data    json                               null comment 'Extension payload',
    occurred_at   datetime default CURRENT_TIMESTAMP not null comment 'Occurrence time',
    constraint fk_user_activity_user
        foreign key (user_id) references sys_user (id)
)
    comment 'User activity log for statistics' charset = utf8mb4;

create index idx_user_activity_type_time
    on user_activity_log (activity_type, occurred_at);

create index idx_user_activity_user_time
    on user_activity_log (user_id, occurred_at);

create table user_coupon
(
    id                       bigint unsigned auto_increment comment 'Primary key'
        primary key,
    user_id                  bigint unsigned                          not null comment 'Student user ID',
    template_id              bigint unsigned                          null comment 'Reserved coupon template ID',
    coupon_name              varchar(128)                             not null comment 'Coupon display name',
    discount_type            varchar(16)                              not null comment 'AMOUNT/PERCENT',
    threshold_amount         decimal(10, 2) default 0.00              not null comment 'Minimum order amount',
    discount_amount          decimal(10, 2)                           null comment 'Fixed discount amount',
    discount_rate            decimal(5, 2)                            null comment 'Percent discount rate',
    scope_type               varchar(16)    default 'ALL'             not null comment 'ALL/MERCHANT/DISH',
    scope_merchant_id        bigint unsigned                          null comment 'Merchant scope ID',
    scope_dish_id            bigint unsigned                          null comment 'Dish scope ID',
    status                   varchar(16)    default 'UNUSED'          not null comment 'UNUSED/USED/EXPIRED',
    source_type              varchar(32)    default 'LOTTERY'         not null comment 'LOTTERY/ACTIVITY/MANUAL',
    source_lottery_record_id bigint unsigned                          null comment 'Source lottery record ID',
    order_id                 bigint unsigned                          null comment 'Used order ID',
    received_at              datetime       default CURRENT_TIMESTAMP not null comment 'Receive time',
    expire_at                datetime                                 null comment 'Expire time',
    used_at                  datetime                                 null comment 'Use time',
    created_at               datetime       default CURRENT_TIMESTAMP not null comment 'Creation time',
    updated_at               datetime       default CURRENT_TIMESTAMP not null on update CURRENT_TIMESTAMP comment 'Update time',
    constraint uk_user_coupon_lottery_record
        unique (user_id, source_type, source_lottery_record_id),
    constraint fk_user_coupon_dish
        foreign key (scope_dish_id) references dish (id),
    constraint fk_user_coupon_lottery_record
        foreign key (source_lottery_record_id) references lottery_record (id),
    constraint fk_user_coupon_merchant
        foreign key (scope_merchant_id) references merchant (id),
    constraint fk_user_coupon_user
        foreign key (user_id) references sys_user (id)
)
    comment 'User coupons claimed from lottery and platform activities' charset = utf8mb4;

create table coupon_draw_record
(
    id             bigint unsigned auto_increment comment 'Primary key'
        primary key,
    user_id        bigint unsigned                    not null comment 'Student user ID',
    pool_id        bigint unsigned                    not null comment 'Pool ID',
    pool_item_id   bigint unsigned                    not null comment 'Selected pool item ID',
    draw_date      date                               not null comment 'Local draw day',
    result_type    varchar(32)                        not null comment 'COUPON/POINT_COMPENSATION',
    user_coupon_id bigint unsigned                    null comment 'Issued user coupon ID',
    point_amount   int      default 0                 not null comment 'Compensation points',
    created_at     datetime default CURRENT_TIMESTAMP not null comment 'Creation time',
    updated_at     datetime default CURRENT_TIMESTAMP not null on update CURRENT_TIMESTAMP comment 'Update time',
    constraint uk_coupon_draw_record_user_day
        unique (user_id, draw_date),
    constraint fk_coupon_draw_record_coupon
        foreign key (user_coupon_id) references user_coupon (id),
    constraint fk_coupon_draw_record_item
        foreign key (pool_item_id) references coupon_draw_pool_item (id),
    constraint fk_coupon_draw_record_pool
        foreign key (pool_id) references coupon_draw_pool (id),
    constraint fk_coupon_draw_record_user
        foreign key (user_id) references sys_user (id)
)
    comment 'Daily coupon draw results' charset = utf8mb4;

create index idx_coupon_draw_record_user_created_at
    on coupon_draw_record (user_id, created_at);

create table meal_order
(
    id                       bigint unsigned auto_increment comment 'Primary key'
        primary key,
    order_no                 varchar(64)                              not null comment 'Order number',
    user_id                  bigint unsigned                          not null comment 'Student user ID',
    merchant_id              bigint unsigned                          not null comment 'Merchant ID',
    dish_id                  bigint unsigned                          not null comment 'Dish ID',
    source_lottery_record_id bigint unsigned                          null comment 'Source lottery record ID',
    user_coupon_id           bigint unsigned                          null comment 'Used coupon ID',
    dish_name                varchar(128)                             not null comment 'Dish name snapshot',
    merchant_name            varchar(128)                             not null comment 'Merchant name snapshot',
    canteen_name             varchar(128)                             not null comment 'Canteen name snapshot',
    unit_price               decimal(10, 2)                           not null comment 'Unit price snapshot',
    quantity                 int            default 1                 not null comment 'Quantity',
    original_amount          decimal(10, 2)                           not null comment 'Original amount',
    discount_amount          decimal(10, 2) default 0.00              not null comment 'Discount amount',
    pay_amount               decimal(10, 2)                           not null comment 'Payable amount',
    remark                   varchar(255)                             null comment 'Student remark',
    order_status             varchar(32)    default 'WAITING_PAY'     not null comment 'WAITING_PAY/PREPARING/COMPLETED/CANCELLED',
    pay_status               varchar(16)    default 'UNPAID'          not null comment 'UNPAID/PAID',
    pay_method               varchar(16)                              null comment 'MOCK',
    transaction_no           varchar(64)    default ''                not null,
    take_no                  varchar(32)                              null comment 'Pickup code',
    paid_at                  datetime                                 null comment 'Pay time',
    completed_at             datetime                                 null comment 'Complete time',
    created_at               datetime       default CURRENT_TIMESTAMP not null comment 'Creation time',
    updated_at               datetime       default CURRENT_TIMESTAMP not null on update CURRENT_TIMESTAMP comment 'Update time',
    constraint uk_meal_order_no
        unique (order_no),
    constraint fk_meal_order_coupon
        foreign key (user_coupon_id) references user_coupon (id),
    constraint fk_meal_order_dish
        foreign key (dish_id) references dish (id),
    constraint fk_meal_order_lottery_record
        foreign key (source_lottery_record_id) references lottery_record (id),
    constraint fk_meal_order_merchant
        foreign key (merchant_id) references merchant (id),
    constraint fk_meal_order_user
        foreign key (user_id) references sys_user (id)
)
    comment 'Student meal orders with mock payment support' charset = utf8mb4;

create index idx_meal_order_merchant_status
    on meal_order (merchant_id, order_status, created_at);

create index idx_meal_order_user_created_at
    on meal_order (user_id, created_at);

create index idx_user_coupon_user_status
    on user_coupon (user_id, status, expire_at);

create table user_preference
(
    id                   bigint unsigned auto_increment comment 'Primary key'
        primary key,
    user_id              bigint unsigned                    not null comment 'Student user ID',
    default_canteen_id   bigint unsigned                    null comment 'Default business area ID',
    default_canteen_type varchar(32)                        null comment 'CANTEEN/CAMPUS_SHOP/PERIPHERY_SHOP',
    min_price            decimal(10, 2)                     null comment 'Preferred min price',
    max_price            decimal(10, 2)                     null comment 'Preferred max price',
    taste_preference     varchar(255)                       null comment 'Preferred tags, comma separated',
    avoid_tags           varchar(255)                       null comment 'Avoided tags, comma separated',
    created_at           datetime default CURRENT_TIMESTAMP not null comment 'Creation time',
    updated_at           datetime default CURRENT_TIMESTAMP not null on update CURRENT_TIMESTAMP comment 'Update time',
    long_term_memory     text                               null comment 'LLM-generated long-term taste/avoidance memory',
    short_term_memory    text                               null comment 'LLM-generated short-term temporary state',
    constraint uk_user_preference_user_id
        unique (user_id),
    constraint fk_user_preference_canteen
        foreign key (default_canteen_id) references canteen (id),
    constraint fk_user_preference_user
        foreign key (user_id) references sys_user (id)
)
    comment 'User preference for lottery and recommendations' charset = utf8mb4;

create index idx_user_preference_canteen_id
    on user_preference (default_canteen_id);

