package com.fast.wms.controller;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.fast.system.controller.BaseController;
import com.fast.system.domain.AjaxResult;
import com.fast.system.domain.TableDataInfo;
import com.fast.wms.domain.StockFreeze;
import com.fast.wms.service.IStockFreezeService;
import jakarta.annotation.Resource;
import org.springframework.web.bind.annotation.*;

/**
 * 库存冻结管理
 */
@RestController
@RequestMapping("/wms/stockFreeze")
public class StockFreezeController extends BaseController {
    @Resource
    private IStockFreezeService stockFreezeService;

    /**
     * 分页查询冻结记录列表
     * 查询条件: 单号模糊/状态/仓库/商品关键词/冻结时间段(beginTime、endTime 格式 yyyy-MM-dd)
     */
    @GetMapping("/selectStockFreezeList")
    public TableDataInfo selectStockFreezeList(StockFreeze stockFreeze) {
        Page<StockFreeze> page = startPage();
        page = stockFreezeService.selectStockFreezeList(page, stockFreeze);
        return getDataTable(page);
    }

    /**
     * 根据冻结单ID查询冻结记录详情(联表带出名称编码)
     */
    @GetMapping("/selectStockFreezeByFreezeId/{freezeId}")
    public AjaxResult selectStockFreezeByFreezeId(@PathVariable Long freezeId) {
        return success(stockFreezeService.selectStockFreezeByFreezeId(freezeId));
    }

    /**
     * 登记冻结(即时生效, 立即累加库存冻结数量, 单号由后端生成)
     */
    @PostMapping("/insertStockFreeze")
    public AjaxResult insertStockFreeze(@RequestBody StockFreeze stockFreeze) {
        return toAjax(stockFreezeService.insertStockFreeze(stockFreeze));
    }

    /**
     * 解冻(支持多次部分解冻, 累计解冻等于冻结数量时状态翻为已解冻)
     */
    @PutMapping("/unfreezeStockFreeze")
    public AjaxResult unfreezeStockFreeze(@RequestBody StockFreeze stockFreeze) {
        return toAjax(stockFreezeService.unfreezeStockFreeze(stockFreeze.getFreezeId(), stockFreeze.getThisUnfreezeQty()));
    }
}