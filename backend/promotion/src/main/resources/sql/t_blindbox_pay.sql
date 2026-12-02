-- 盲盒先支付后抽奖：盲盒单加支付状态，支付单加业务类型
ALTER TABLE t_blindbox_order
    ADD COLUMN status TINYINT NOT NULL DEFAULT 0 COMMENT '0待支付 1已支付 2已抽',
    ADD COLUMN payment_no VARCHAR(64) DEFAULT NULL COMMENT '关联支付单号';

ALTER TABLE t_payment
    ADD COLUMN biz_type VARCHAR(16) NOT NULL DEFAULT 'ORDER' COMMENT '业务类型:ORDER订单 BLINDBOX盲盒';