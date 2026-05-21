package com.ingredion.core.servlets;

import com.day.cq.search.QueryBuilder;
import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonObject;
import com.ingredion.core.bean.SdsDocumentView;
import com.ingredion.core.bean.TechnicalDocumentsView;
import com.ingredion.core.helpers.IngredientAssets;
import com.ingredion.core.services.asset.IngredionAssetManager;
import com.ingredion.core.services.product.ProductManager;
import com.ingredion.core.services.sds.services.SdsLocaleService;
import com.ingredion.core.services.taxonomy.models.Product;
import com.ingredion.core.services.taxonomy.models.ProductContentFragment;
import com.ingredion.core.services.taxonomy.models.ProductSummary;
import com.ingredion.core.services.taxonomy.models.Region;
import com.ingredion.core.util.IngredionConstants;
import org.apache.commons.lang3.StringUtils;
import org.apache.sling.api.SlingHttpServletRequest;
import org.apache.sling.api.SlingHttpServletResponse;
import org.apache.sling.api.servlets.HttpConstants;
import org.apache.sling.api.servlets.ServletResolverConstants;
import org.apache.sling.api.servlets.SlingSafeMethodsServlet;
import org.osgi.framework.Constants;
import org.osgi.service.component.annotations.Component;
import org.osgi.service.component.annotations.Reference;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import javax.servlet.Servlet;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

@Component(
        service = Servlet.class,
        property = {
                Constants.SERVICE_DESCRIPTION + "=Ingredient View Documents",
                ServletResolverConstants.SLING_SERVLET_METHODS + IngredionConstants.EQUAL + HttpConstants.METHOD_GET,
                ServletResolverConstants.SLING_SERVLET_SELECTORS + IngredionConstants.EQUAL  + IngredionConstants.VIEW_SELECTOR,
                ServletResolverConstants.SLING_SERVLET_PATHS + IngredionConstants.EQUAL + IngredientsDocumentsViewServlet.PATH,
                ServletResolverConstants.SLING_SERVLET_EXTENSIONS + IngredionConstants.EQUAL + IngredionConstants.JSON_EXTENSION
        }
)
public class IngredientsDocumentsViewServlet extends SlingSafeMethodsServlet {

    private static final long serialVersionUID = 1L;
    private static final Logger log = LoggerFactory.getLogger(IngredientsDocumentsViewServlet.class);
    public static final String PATH = "/bin/ingredion-com/documents";
    @Reference
    private transient ProductManager productPageManager;

    @Reference
    private transient IngredionAssetManager assetManager;

    @Reference
    private transient SdsLocaleService sdsLocaleService;
    @Reference
    private transient QueryBuilder queryBuilder;


    private transient ProductSummary productSummary;
    @Override
    protected void doGet(final SlingHttpServletRequest req,
                         final SlingHttpServletResponse resp) {
        try {
            String[] selectors = req.getRequestPathInfo().getSelectors();
            Region region = null;
            if (selectors.length == 2 && "view".equals(selectors[1])) {
                String regionName = selectors[0];
                region = new Region(regionName,regionName,regionName);
            }
            String productId = req.getParameter("productId");
            List<TechnicalDocumentsView> technicalDocumentAssetsViewList = new ArrayList<>();
            List<SdsDocumentView> sdsAssetsViewList = new ArrayList<>();
            if (!StringUtils.isEmpty(productId) && Objects.nonNull(region)) {
                productSummary = productPageManager.getProduct(Objects.requireNonNull(region.getName()), productId, queryBuilder, req);
                IngredientAssets ingredientAssets = new IngredientAssets();
                log.info("productid and region is {} and {}", productId,region.getName());
                technicalDocumentAssetsViewList = ingredientAssets.getTechnicalDocumentAssetsViewList(assetManager, region, Integer.parseInt(productId));
                log.info("techdoc is {}",technicalDocumentAssetsViewList);
                sdsAssetsViewList = ingredientAssets.getSdsAssetsViewList(assetManager, productSummary.getProductNumber(), sdsLocaleService);
            }
            JsonObject documentsListJsonObject = new JsonObject();
            resp.setContentType("application/json");
            resp.setCharacterEncoding("UTF-8");
            GsonBuilder builder = new GsonBuilder();
            Gson gson = builder.create();
            if (technicalDocumentAssetsViewList.size() > 0) {
                documentsListJsonObject.add("technicalDocuments", gson.toJsonTree(technicalDocumentAssetsViewList));
            }
            if (sdsAssetsViewList.size() > 0) {
                documentsListJsonObject.add("sdsDocuments", gson.toJsonTree(sdsAssetsViewList));
            }
            resp.getWriter().write(documentsListJsonObject.toString());
        } catch (IOException e) {
            log.error("IOEException in DocumentsViewServlet");
        }
    }

}
