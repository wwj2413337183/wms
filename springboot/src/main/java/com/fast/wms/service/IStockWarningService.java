package com.fast.wms.service;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.fast.wms.domain.StockWarning;

/***
 * 库存预警 service
 */
public interface IStockWarningService {

    /**
     * 多条件分页查询库存预警列表
     *
     * @param page  分页对象
     * @param query 查询条件
     * @return 分页结果
     */
    Page<StockWarning> selectWarningList(Page<StockWarning> page,StockWarning query);

}