package com.fast.wms.controller;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.fast.system.controller.BaseController;
import com.fast.system.domain.TableDataInfo;
import com.fast.wms.domain.StockWarning;
import com.fast.wms.service.IStockWarningService;
import jakarta.annotation.Resource;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * 库存预警
 *
 * 按商品维度全仓汇总库存与安全库存下限/库存上限实时比较, 提供低库存/超储两类预警的
 * 多条件分页查询(库存预警列表页)
 */
@RestController
@RequestMapping("/wms/warning")
public class StockWarningController extends BaseController {
    @Resource
    private IStockWarningService stockWarningService;

    /**
     * 分页查询库存预警列表(库存预警列表页)
     * 查询条件: 预警类型(1低库存/2超储, 空=全部)/商品关键词(编码或名称模糊)
     */
    @GetMapping("/selectWarningList")
    public TableDataInfo selectWarningList(StockWarning stockWarning) {
        Page<StockWarning> page = startPage();
        page = stockWarningService.selectWarningList(page, stockWarning);
        return getDataTable(page);
    }
}