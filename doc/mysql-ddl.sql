create database if not exists consulation;

create table consulation.consul_no_seq
(
    seq_date  varchar(8) not null
        primary key,
    seq_value bigint     not null
);

create table consulation.consulation
(
    id            int auto_increment
        primary key,
    consul_no     varchar(32)                         null comment '编号',
    company_name  varchar(32)                         not null,
    user_name     varchar(32)                         not null,
    consul_type   varchar(32)                         not null,
    consul_time   timestamp default CURRENT_TIMESTAMP null,
    consul_status varchar(32)                         not null,
    dr            int       default 0                 not null comment '1 逻辑删除   0 正常'
);

create table consulation.customer_email_configs
(
    id           int auto_increment
        primary key,
    email        varchar(100)                       not null,
    project_type int                                not null comment '项目类型：1、新项目   2、老项目',
    created_at   datetime default CURRENT_TIMESTAMP null,
    constraint email
        unique (email)
)
    collate = utf8mb4_unicode_ci;

create index idx_email
    on consulation.customer_email_configs (email);

create table consulation.email_send_limits
(
    id         int auto_increment
        primary key,
    email      varchar(100)                       not null,
    created_at datetime default CURRENT_TIMESTAMP null,
    constraint email
        unique (email)
)
    collate = utf8mb4_unicode_ci;

create index idx_email
    on consulation.email_send_limits (email);

create table consulation.email_verification_codes
(
    id         int auto_increment
        primary key,
    email      varchar(100)                       not null,
    code       varchar(6)                         not null,
    created_at datetime default CURRENT_TIMESTAMP null,
    expired_at datetime                           not null,
    constraint email
        unique (email)
)
    collate = utf8mb4_unicode_ci;

create index idx_email
    on consulation.email_verification_codes (email);

create index idx_expired
    on consulation.email_verification_codes (expired_at);

create table consulation.sms_send_limits
(
    id           int auto_increment
        primary key,
    phone_number varchar(15)                        not null,
    send_at      datetime default CURRENT_TIMESTAMP null
)
    collate = utf8mb4_unicode_ci;

create index idx_phone
    on consulation.sms_send_limits (phone_number);

create table consulation.sms_verification_codes
(
    id           int auto_increment
        primary key,
    phone_number varchar(15)                        not null,
    code         varchar(6)                         not null,
    created_at   datetime default CURRENT_TIMESTAMP null,
    expired_at   datetime                           not null,
    constraint phone_number
        unique (phone_number)
)
    collate = utf8mb4_unicode_ci;

create index idx_expired
    on consulation.sms_verification_codes (expired_at);

create index idx_phone
    on consulation.sms_verification_codes (phone_number);

create table consulation.user
(
    id            int auto_increment
        primary key,
    user_name     varchar(32)                         not null,
    phone         varchar(32)                         not null,
    email         varchar(32)                         not null,
    position      varchar(32)                         not null,
    company_name  varchar(32)                         null,
    open_id       varchar(32)                         null,
    status        int       default 1                 not null comment '1 正常   0 不正常',
    register_time timestamp default CURRENT_TIMESTAMP not null,
    dr            int       default 0                 not null
);

