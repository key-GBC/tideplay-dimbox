package com.dimbox.product.service.impl;

import com.baomidou.mybatisplus.core.conditions.Wrapper;
import com.baomidou.mybatisplus.core.MybatisConfiguration;
import com.baomidou.mybatisplus.core.metadata.TableInfoHelper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.dimbox.common.result.PageResult;
import com.dimbox.product.dto.ProductListItemDto;
import com.dimbox.product.dto.ProductListQueryDto;
import com.dimbox.product.dto.ProductSaveRequestDto;
import com.dimbox.product.dto.SkuRequestDto;
import com.dimbox.product.cache.ProductCacheService;
import com.dimbox.product.entity.Category;
import com.dimbox.product.entity.Product;
import com.dimbox.product.entity.ProductSku;
import com.dimbox.product.mapper.BrandMapper;
import com.dimbox.product.mapper.CategoryMapper;
import com.dimbox.product.mapper.ProductMapper;
import com.dimbox.product.mapper.ProductSkuMapper;
import org.apache.ibatis.builder.MapperBuilderAssistant;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentMatchers;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * ProductServiceImpl 单元测试。
 * 重点验证商品列表的「最低价」计算逻辑。
 */
@ExtendWith(MockitoExtension.class)
class ProductServiceImplTest {

    @BeforeAll
    static void initTableInfo() {
        MybatisConfiguration configuration = new MybatisConfiguration();
        MapperBuilderAssistant assistant = new MapperBuilderAssistant(configuration, "");
        TableInfoHelper.initTableInfo(assistant, Product.class);
        TableInfoHelper.initTableInfo(assistant, ProductSku.class);
    }

    @Mock
    private ProductMapper productMapper;
    @Mock
    private ProductSkuMapper productSkuMapper;
    @Mock
    private CategoryMapper categoryMapper;
    @Mock
    private BrandMapper brandMapper;
    @Mock
    private ProductCacheService productCacheService;

    @InjectMocks
    private ProductServiceImpl productService;

    @Test
    void page_返回SKU最低价() {
        // 查询参数：第 1 页，每页 10 条
        ProductListQueryDto query = new ProductListQueryDto();
        query.setPageNum(1);
        query.setPageSize(10);

        Product product = new Product();
        product.setId(100L);
        product.setName("MOLLY 系列盲盒");
        product.setStatus(1);

        // mock 分页查询结果
        Page<Product> pageResult = new Page<>();
        pageResult.setRecords(List.of(product));
        pageResult.setTotal(1);
        when(productMapper.selectPage(
                ArgumentMatchers.<Page<Product>>any(),
                ArgumentMatchers.<Wrapper<Product>>any()))
                .thenReturn(pageResult);

        // 两个 SKU：价格 6900 和 5900，预期最低价为 5900
        ProductSku sku1 = new ProductSku();
        sku1.setProductId(100L);
        sku1.setPrice(6900);
        ProductSku sku2 = new ProductSku();
        sku2.setProductId(100L);
        sku2.setPrice(5900);
        when(productSkuMapper.selectList(ArgumentMatchers.<Wrapper<ProductSku>>any()))
                .thenReturn(List.of(sku1, sku2));

        PageResult<ProductListItemDto> result = productService.page(query);

        assertThat(result.getTotal()).isEqualTo(1);
        assertThat(result.getRecords()).hasSize(1);
        assertThat(result.getRecords().get(0).getPrice()).isEqualTo(5900);
    }

    @Test
    void update_增量同步SKU_新增更新删除且保留库存() {
        // 已有两个 SKU：id=1 会更新，id=2 会删除
        ProductSku old1 = new ProductSku();
        old1.setId(1L);
        old1.setProductId(100L);
        old1.setSkuName("旧款");
        old1.setPrice(100);
        old1.setStock(5);
        ProductSku old2 = new ProductSku();
        old2.setId(2L);
        old2.setProductId(100L);
        old2.setSkuName("要删除");
        old2.setPrice(200);
        old2.setStock(10);

        when(productMapper.selectById(100L)).thenReturn(new Product());
        when(categoryMapper.selectById(1L)).thenReturn(new Category());
        when(productSkuMapper.selectList(ArgumentMatchers.<Wrapper<ProductSku>>any()))
                .thenReturn(List.of(old1, old2));

        // 请求：id=1 更新价格，id=null 新增
        SkuRequestDto updateReq = new SkuRequestDto();
        updateReq.setId(1L);
        updateReq.setSkuName("新款");
        updateReq.setPrice(150);
        updateReq.setStock(999);

        SkuRequestDto addReq = new SkuRequestDto();
        addReq.setSkuName("新增款");
        addReq.setPrice(300);
        addReq.setStock(20);

        ProductSaveRequestDto request = new ProductSaveRequestDto();
        request.setCategoryId(1L);
        request.setName("测试商品");
        request.setSkus(List.of(updateReq, addReq));

        productService.update(100L, request);

        // 新增一次
        verify(productSkuMapper).insert(any(ProductSku.class));
        // 更新 id=1，且不写 stock（保留原库存）
        ArgumentCaptor<ProductSku> captor = ArgumentCaptor.forClass(ProductSku.class);
        verify(productSkuMapper).updateById(captor.capture());
        assertThat(captor.getValue().getId()).isEqualTo(1L);
        assertThat(captor.getValue().getStock()).isNull();
        // 删除 id=2
        verify(productSkuMapper).deleteById(2L);
    }
}
