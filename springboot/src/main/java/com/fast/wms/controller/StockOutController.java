package com.fast.wms.controller;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.fast.system.controller.BaseController;
import com.fast.system.domain.AjaxResult;
import com.fast.system.domain.TableDataInfo;
import com.fast.wms.domain.StockOut;
import com.fast.wms.service.IStockOutService;
import jakarta.annotation.Resource;
import org.springframework.web.bind.annotation.*;

/**
 * 出库单管理
 */
@RestController
@RequestMapping("/wms/stockOut")
public class StockOutController extends BaseController {
    @Resource
    private IStockOutService stockOutService;

    /**
     * 分页查询出库单列表
     * 查询条件: 单号模糊/出库类型/状态/仓库/创建时间段(beginTime、endTime 格式 yyyy-MM-dd)
     */
    @GetMapping("/selectStockOutList")
    public TableDataInfo selectStockOutList(StockOut stockOut) {
        Page<StockOut> page = startPage();
        page = stockOutService.selectStockOutList(page, stockOut);
        return getDataTable(page);
    }

    /**
     * 根据出库单ID查询出库单详情(主单 + 全部明细)
     */
    @GetMapping("/selectStockOutByStockOutId/{stockOutId}")
    public AjaxResult selectStockOutByStockOutId(@PathVariable Long stockOutId) {
        return success(stockOutService.selectStockOutByStockOutId(stockOutId));
    }

    /**
     * 新增出库单(保存为草稿, 单号由后端生成)
     */
    @PostMapping("/insertStockOut")
    public AjaxResult insertStockOut(@RequestBody StockOut stockOut) {
        return toAjax(stockOutService.insertStockOut(stockOut));
    }

    /**
     * 修改出库单(仅草稿状态可改)
     */
    @PutMapping("/updateStockOut")
    public AjaxResult updateStockOut(@RequestBody StockOut stockOut) {
        return toAjax(stockOutService.updateStockOut(stockOut));
    }

    /**
     * 删除出库单(仅草稿状态可删)
     */
    @DeleteMapping("/deleteStockOutByStockOutIds/{stockOutIds}")
    public AjaxResult deleteStockOutByStockOutIds(@PathVariable Long[] stockOutIds) {
        return toAjax(stockOutService.deleteStockOutByStockOutIds(stockOutIds));
    }

    /**
     * 提交审核(草稿 → 待审核)
     */
    @PutMapping("/submitStockOut/{stockOutId}")
    public AjaxResult submitStockOut(@PathVariable Long stockOutId) {
        return toAjax(stockOutService.submitStockOut(stockOutId));
    }

    /**
     * 审核通过(待审核 → 已审核)
     */
    @PutMapping("/auditStockOut/{stockOutId}")
    public AjaxResult auditStockOut(@PathVariable Long stockOutId) {
        return toAjax(stockOutService.auditStockOut(stockOutId));
    }

    /**
     * 驳回(待审核 → 草稿)
     */
    @PutMapping("/rejectStockOut/{stockOutId}")
    public AjaxResult rejectStockOut(@PathVariable Long stockOutId) {
        return toAjax(stockOutService.rejectStockOut(stockOutId));
    }

    /**
     * 取消(草稿/待审核 → 已取消)
     */
    @PutMapping("/cancelStockOut/{stockOutId}")
    public AjaxResult cancelStockOut(@PathVariable Long stockOutId) {
        return toAjax(stockOutService.cancelStockOut(stockOutId));
    }

    /**
     * 执行出库(已审核 → 已出库, 强校验并扣减库存、写库存流水)
     */
    @PutMapping("/executeStockOut/{stockOutId}")
    public AjaxResult executeStockOut(@PathVariable Long stockOutId) {
        return toAjax(stockOutService.executeStockOut(stockOutId));
    }
}