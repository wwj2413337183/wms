package com.fast.wms.controller;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.fast.system.controller.BaseController;
import com.fast.system.domain.AjaxResult;
import com.fast.system.domain.TableDataInfo;
import com.fast.wms.domain.StockAdjust;
import com.fast.wms.service.IStockAdjustService;
import jakarta.annotation.Resource;
import org.springframework.web.bind.annotation.*;

/**
 * 库存调整单管理
 */
@RestController
@RequestMapping("/wms/stockAdjust")
public class StockAdjustController extends BaseController {
    @Resource
    private IStockAdjustService stockAdjustService;

    /**
     * 分页查询调整单列表
     * 查询条件: 单号模糊/调整类型/状态/仓库/商品关键词/创建时间段(beginTime、endTime 格式 yyyy-MM-dd)
     */
    @GetMapping("/selectStockAdjustList")
    public TableDataInfo selectStockAdjustList(StockAdjust stockAdjust) {
        Page<StockAdjust> page = startPage();
        page = stockAdjustService.selectStockAdjustList(page, stockAdjust);
        return getDataTable(page);
    }

    /**
     * 根据调整单ID查询调整单详情(联表带出名称编码)
     */
    @GetMapping("/selectStockAdjustByAdjustId/{adjustId}")
    public AjaxResult selectStockAdjustByAdjustId(@PathVariable Long adjustId) {
        return success(stockAdjustService.selectStockAdjustByAdjustId(adjustId));
    }

    /**
     * 新增调整单(保存为草稿, 单号由后端生成)
     */
    @PostMapping("/insertStockAdjust")
    public AjaxResult insertStockAdjust(@RequestBody StockAdjust stockAdjust) {
        return toAjax(stockAdjustService.insertStockAdjust(stockAdjust));
    }

    /**
     * 修改调整单(仅草稿状态可改)
     */
    @PutMapping("/updateStockAdjust")
    public AjaxResult updateStockAdjust(@RequestBody StockAdjust stockAdjust) {
        return toAjax(stockAdjustService.updateStockAdjust(stockAdjust));
    }

    /**
     * 删除调整单(仅草稿状态可删)
     */
    @DeleteMapping("/deleteStockAdjustByAdjustIds/{adjustIds}")
    public AjaxResult deleteStockAdjustByAdjustIds(@PathVariable Long[] adjustIds) {
        return toAjax(stockAdjustService.deleteStockAdjustByAdjustIds(adjustIds));
    }

    /**
     * 提交审核(草稿 → 待审核)
     */
    @PutMapping("/submitAdjust/{adjustId}")
    public AjaxResult submitAdjust(@PathVariable Long adjustId) {
        return toAjax(stockAdjustService.submitAdjust(adjustId));
    }

    /**
     * 审核通过(待审核 → 已审核)
     */
    @PutMapping("/auditAdjust/{adjustId}")
    public AjaxResult auditAdjust(@PathVariable Long adjustId) {
        return toAjax(stockAdjustService.auditAdjust(adjustId));
    }

    /**
     * 驳回(待审核 → 草稿)
     */
    @PutMapping("/rejectAdjust/{adjustId}")
    public AjaxResult rejectAdjust(@PathVariable Long adjustId) {
        return toAjax(stockAdjustService.rejectAdjust(adjustId));
    }

    /**
     * 取消(草稿/待审核/已审核未执行 → 已取消)
     */
    @PutMapping("/cancelAdjust/{adjustId}")
    public AjaxResult cancelAdjust(@PathVariable Long adjustId) {
        return toAjax(stockAdjustService.cancelAdjust(adjustId));
    }

    /**
     * 执行调整(已审核 → 已执行, 调增累加/调减强校验并扣减库存、写库存流水)
     */
    @PutMapping("/executeAdjust/{adjustId}")
    public AjaxResult executeAdjust(@PathVariable Long adjustId) {
        return toAjax(stockAdjustService.executeAdjust(adjustId));
    }
}