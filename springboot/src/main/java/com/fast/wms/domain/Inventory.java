package com.fast.wms.domain;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.fasterxml.jackson.annotation.JsonFormat;
import lombok.Data;

import java.util.Date;

/**
 * 实时库存对象 inventory
 *
 * 库存系统的核心表: 所有库存变动(入库/出库/调整/移库/盘点)最终都落到这里。
 * 粒度 = 仓库 + 库位 + 商品 + 批次, 四字段组合有唯一索引, 同维度只有一条记录, 数量在其上累加。
 * 可用数量 = qty - frozen_qty(冻结功能 P1 预留, 当前 frozen_qty 恒为 0)。
 */
@Data
@TableName("inventory")
public class Inventory {
    //库存ID(主键)
    @TableId(value = "inventory_id", type = IdType.AUTO)
    private Long inventoryId;
    //仓库ID
    @TableField("warehouse_id")
    private Long warehouseId;
    //库位ID
    @TableField("location_id")
    private Long locationId;
    //商品ID
    @TableField("goods_id")
    private Long goodsId;
    //批次号(无批次商品统一存空串)
    @TableField("batch_no")
    private String batchNo;
    //在库数量
    @TableField("qty")
    private Integer qty;
    //冻结数量(P1预留), 可用数量 = qty - frozenQty
    @TableField("frozen_qty")
    private Integer frozenQty;
    //创建时间(首次产生该维度库存时由数据库 DEFAULT CURRENT_TIMESTAMP 自动填充)
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    @TableField("create_time")
    private Date createTime;
    //最后变动时间(数据库 ON UPDATE CURRENT_TIMESTAMP 自动维护, 后端不用手动赋值)
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    @TableField("update_time")
    private Date updateTime;
    //仓库名称(非数据库字段, 商品列表「库存」弹窗联表查询填充)
    @TableField(exist = false)
    private String warehouseName;
    //库位编码(非数据库字段, 同上)
    @TableField(exist = false)
    private String locationCode;
    //商品编码
    @TableField(exist = false)
    private String goodsCode;
    //商品名称
    @TableField(exist = false)
    private String goodsName;
    //规格型号
    @TableField(exist = false)
    private String spec;
    //基本单位
    @TableField(exist = false)
    private String unit;
    //当前库存汇总(非数据库字段, 仅 selectInventorySumByGoodsIds 按商品维度汇总查询时填充, 供商品列表回显)
    @TableField(exist = false)
    private Integer totalQty;
    //可用库存汇总(非数据库字段, 同上)
    @TableField(exist = false)
    private Integer availableQty;
    //商品关键词
    @TableField(exist = false)
    private String goodsKeyword;
    //所属库区ID
    @TableField(exist = false)
    private Long areaId;
}