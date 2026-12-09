package com.fast.wms.controller;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.fast.system.controller.BaseController;
import com.fast.system.domain.AjaxResult;
import com.fast.system.domain.TableDataInfo;
import com.fast.wms.domain.StockMove;
import com.fast.wms.service.IStockMoveService;
import jakarta.annotation.Resource;
import org.springframework.web.bind.annotation.*;

/**
 * 移库单管理
 */
@RestController
@RequestMapping("/wms/stockMove")
public class StockMoveController extends BaseController {
    @Resource
    private IStockMoveService stockMoveService;

    /**
     * 分页查询移库单列表
     * 查询条件: 单号模糊/状态/仓库/商品关键词/创建时间段(beginTime、endTime 格式 yyyy-MM-dd)
     */
    @GetMapping("/selectStockMoveList")
    public TableDataInfo selectStockMoveList(StockMove stockMove) {
        Page<StockMove> page = startPage();
        page = stockMoveService.selectStockMoveList(page, stockMove);
        return getDataTable(page);
    }

    /**
     * 根据移库单ID查询移库单详情(联表带出名称编码)
     */
    @GetMapping("/selectStockMoveByMoveId/{moveId}")
    public AjaxResult selectStockMoveByMoveId(@PathVariable Long moveId) {
        return success(stockMoveService.selectStockMoveByMoveId(moveId));
    }

    /**
     * 新增移库单(保存为待移库, 单号由后端生成)
     */
    @PostMapping("/insertStockMove")
    public AjaxResult insertStockMove(@RequestBody StockMove stockMove) {
        return toAjax(stockMoveService.insertStockMove(stockMove));
    }

    /**
     * 修改移库单(仅待移库状态可改)
     */
    @PutMapping("/updateStockMove")
    public AjaxResult updateStockMove(@RequestBody StockMove stockMove) {
        return toAjax(stockMoveService.updateStockMove(stockMove));
    }

    /**
     * 删除移库单(仅待移库状态可删)
     */
    @DeleteMapping("/deleteStockMoveByMoveIds/{moveIds}")
    public AjaxResult deleteStockMoveByMoveIds(@PathVariable Long[] moveIds) {
        return toAjax(stockMoveService.deleteStockMoveByMoveIds(moveIds));
    }

    /**
     * 执行移库(待移库 → 已完成, 源库位扣减、目标库位累加, 同事务写两条库存流水)
     */
    @PutMapping("/executeMove/{moveId}")
    public AjaxResult executeMove(@PathVariable Long moveId) {
        return toAjax(stockMoveService.executeMove(moveId));
    }

    /**
     * 取消(待移库 → 已取消)
     */
    @PutMapping("/cancelMove/{moveId}")
    public AjaxResult cancelMove(@PathVariable Long moveId) {
        return toAjax(stockMoveService.cancelMove(moveId));
    }
}