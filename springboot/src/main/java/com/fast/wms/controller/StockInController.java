package com.fast.wms.controller;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.fast.system.controller.BaseController;
import com.fast.system.domain.AjaxResult;
import com.fast.system.domain.TableDataInfo;
import com.fast.wms.domain.StockIn;
import com.fast.wms.service.IStockInService;
import jakarta.annotation.Resource;
import org.springframework.web.bind.annotation.*;

/**
 * 入库单管理
 */
@RestController
@RequestMapping("/wms/stockIn")
public class StockInController extends BaseController {
    @Resource
    private IStockInService stockInService;

    /**
     * 分页查询入库单列表
     * 查询条件: 单号模糊/入库类型/状态/仓库/创建时间段(beginTime、endTime 格式 yyyy-MM-dd)
     */
    @GetMapping("/selectStockInList")
    public TableDataInfo selectStockInList(StockIn stockIn) {
        Page<StockIn> page = startPage();
        page = stockInService.selectStockInList(page, stockIn);
        return getDataTable(page);
    }

    /**
     * 根据入库单ID查询入库单详情(主单 + 全部明细)
     */
    @GetMapping("/selectStockInByStockInId/{stockInId}")
    public AjaxResult selectStockInByStockInId(@PathVariable Long stockInId) {
        return success(stockInService.selectStockInByStockInId(stockInId));
    }

    /**
     * 新增入库单(保存为草稿, 单号由后端生成)
     */
    @PostMapping("/insertStockIn")
    public AjaxResult insertStockIn(@RequestBody StockIn stockIn) {
        return toAjax(stockInService.insertStockIn(stockIn));
    }

    /**
     * 修改入库单(仅草稿状态可改)
     */
    @PutMapping("/updateStockIn")
    public AjaxResult updateStockIn(@RequestBody StockIn stockIn) {
        return toAjax(stockInService.updateStockIn(stockIn));
    }

    /**
     * 删除入库单(仅草稿状态可删)
     */
    @DeleteMapping("/deleteStockInByStockInIds/{stockInIds}")
    public AjaxResult deleteStockInByStockInIds(@PathVariable Long[] stockInIds) {
        return toAjax(stockInService.deleteStockInByStockInIds(stockInIds));
    }

    /**
     * 提交审核(草稿 → 待审核)
     */
    @PutMapping("/submitStockIn/{stockInId}")
    public AjaxResult submitStockIn(@PathVariable Long stockInId) {
        return toAjax(stockInService.submitStockIn(stockInId));
    }

    /**
     * 审核通过(待审核 → 已审核)
     */
    @PutMapping("/auditStockIn/{stockInId}")
    public AjaxResult auditStockIn(@PathVariable Long stockInId) {
        return toAjax(stockInService.auditStockIn(stockInId));
    }

    /**
     * 驳回(待审核 → 草稿)
     */
    @PutMapping("/rejectStockIn/{stockInId}")
    public AjaxResult rejectStockIn(@PathVariable Long stockInId) {
        return toAjax(stockInService.rejectStockIn(stockInId));
    }

    /**
     * 取消(草稿/待审核 → 已取消)
     */
    @PutMapping("/cancelStockIn/{stockInId}")
    public AjaxResult cancelStockIn(@PathVariable Long stockInId) {
        return toAjax(stockInService.cancelStockIn(stockInId));
    }

    /**
     * 执行入库(已审核 → 已入库, 累加库存并写库存流水)
     */
    @PutMapping("/executeStockIn/{stockInId}")
    public AjaxResult executeStockIn(@PathVariable Long stockInId) {
        return toAjax(stockInService.executeStockIn(stockInId));
    }
}