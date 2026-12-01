-- 盲盒抽盒记录增加 order_no 唯一索引，作为 MQ 消费的幂等键
ALTER TABLE t_blindbox_order
    ADD UNIQUE KEY uk_blindbox_order_no (order_no);