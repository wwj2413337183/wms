package com.fast.wms.domain;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

/**
 * 出库单明细对象 stock_out_item
 *
 * 主子表结构的子表: 每条明细 = 商品 + 数量 + 批次 + 拣货库位。
 * 商品+库位+批次三者共同定位要扣减的库存维度(与 inventory 的唯一维度一致)。
 * 批次号选填, 未填统一存空串(与 inventory 表的约定一致, 避开唯一索引对 NULL 不去重的问题)。
 *
 * 字段裁剪说明(按需求): 无单价/生产日期/失效日期 —— 出库不产生这些信息, 效期信息在库存/入库侧。
 */
@Data
@TableName("stock_out_item")
public class StockOutItem {
    //明细ID(主键)
    @TableId(value = "item_id", type = IdType.AUTO)
    private Long itemId;
    //所属出库单ID(关联stock_out.stock_out_id)
    @TableField("stock_out_id")
    private Long stockOutId;
    //商品ID(关联goods.goods_id)
    @TableField("goods_id")
    private Long goodsId;
    //出库数量(必须大于0)
    @TableField("qty")
    private Integer qty;
    //批次号(选填, 未填存空串, 出库时按空串维度扣减"无批次"库存)
    @TableField("batch_no")
    private String batchNo;
    //拣货库位ID(关联location.location_id, 必须属于主单仓库)
    @TableField("location_id")
    private Long locationId;
    //商品编码(非数据库字段, 详情联表查询填充)
    @TableField(exist = false)
    private String goodsCode;
    //商品名称(非数据库字段, 同上)
    @TableField(exist = false)
    private String goodsName;
    //规格型号(非数据库字段, 同上)
    @TableField(exist = false)
    private String spec;
    //基本单位(非数据库字段, 同上)
    @TableField(exist = false)
    private String unit;
    //库位编码(非数据库字段, 详情联表查询填充, 前端直接显示)
    @TableField(exist = false)
    private String locationCode;
}