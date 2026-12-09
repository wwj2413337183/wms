package com.fast.wms.service.impl;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.fast.wms.domain.StockWarning;
import com.fast.wms.mapper.StockWarningMapper;
import com.fast.wms.service.IStockWarningService;
import jakarta.annotation.Resource;
import org.springframework.stereotype.Service;

/***
 * 库存预警 业务实现
 */
@Service
public class StockWarningServiceImpl implements IStockWarningService {
    @Resource
    private StockWarningMapper stockWarningMapper;

    /**
     * 多条件分页查询库存预警列表
     *
     * @param page  分页对象
     * @param query 查询条件
     * @return 分页结果
     */
    @Override
    public Page<StockWarning> selectWarningList(Page<StockWarning> page, StockWarning query) {
        return stockWarningMapper.selectWarningList(page, query);
    }
}