package com.fast.wms.controller;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.fast.system.controller.BaseController;
import com.fast.system.domain.AjaxResult;
import com.fast.system.domain.TableDataInfo;
import com.fast.wms.domain.StockCheck;
import com.fast.wms.service.IStockCheckService;
import jakarta.annotation.Resource;
import org.springframework.web.bind.annotation.*;

/**
 * 盘点单管理
 */
@RestController
@RequestMapping("/wms/stockCheck")
public class StockCheckController extends BaseController {
    @Resource
    private IStockCheckService stockCheckService;

    /**
     * 分页查询盘点单列表
     * 查询条件: 单号模糊/状态/仓库/创建时间段(beginTime、endTime 格式 yyyy-MM-dd)
     */
    @GetMapping("/selectStockCheckList")
    public TableDataInfo selectStockCheckList(StockCheck stockCheck) {
        Page<StockCheck> page = startPage();
        page = stockCheckService.selectStockCheckList(page, stockCheck);
        return getDataTable(page);
    }

    /**
     * 根据盘点单ID查询盘点单详情(主单联表带出名称 + 全部明细)
     */
    @GetMapping("/selectStockCheckByCheckId/{checkId}")
    public AjaxResult selectStockCheckByCheckId(@PathVariable Long checkId) {
        return success(stockCheckService.selectStockCheckByCheckId(checkId));
    }

    /**
     * 新增盘点单(按范围对当前库存生成账面快照, 单号由后端生成)
     */
    @PostMapping("/insertStockCheck")
    public AjaxResult insertStockCheck(@RequestBody StockCheck stockCheck) {
        return toAjax(stockCheckService.insertStockCheck(stockCheck));
    }

    /**
     * 开始盘点(待盘点 → 盘点中)
     */
    @PutMapping("/startCheck/{checkId}")
    public AjaxResult startCheck(@PathVariable Long checkId) {
        return toAjax(stockCheckService.startCheck(checkId));
    }

    /**
     * 保存实盘录入(盘点中可多次保存进度)
     */
    @PutMapping("/saveCheckItems")
    public AjaxResult saveCheckItems(@RequestBody StockCheck stockCheck) {
        return toAjax(stockCheckService.saveCheckItems(stockCheck));
    }

    /**
     * 提交盘点(盘点中 → 待审核, 校验全部明细已录入并计算差异)
     */
    @PutMapping("/submitCheck/{checkId}")
    public AjaxResult submitCheck(@PathVariable Long checkId) {
        return toAjax(stockCheckService.submitCheck(checkId));
    }

    /**
     * 审核通过(待审核 → 已完成, 差异自动调账并写库存流水)
     */
    @PutMapping("/auditCheck/{checkId}")
    public AjaxResult auditCheck(@PathVariable Long checkId) {
        return toAjax(stockCheckService.auditCheck(checkId));
    }

    /**
     * 驳回(待审核 → 盘点中, 退回修正实盘数量)
     */
    @PutMapping("/rejectCheck/{checkId}")
    public AjaxResult rejectCheck(@PathVariable Long checkId) {
        return toAjax(stockCheckService.rejectCheck(checkId));
    }

    /**
     * 取消(待盘点/盘点中/待审核 → 已取消)
     */
    @PutMapping("/cancelCheck/{checkId}")
    public AjaxResult cancelCheck(@PathVariable Long checkId) {
        return toAjax(stockCheckService.cancelCheck(checkId));
    }

    /**
     * 删除盘点单(仅待盘点状态)
     */
    @DeleteMapping("/deleteStockCheckByCheckIds/{checkIds}")
    public AjaxResult deleteStockCheckByCheckIds(@PathVariable Long[] checkIds) {
        return toAjax(stockCheckService.deleteStockCheckByCheckIds(checkIds));
    }
}