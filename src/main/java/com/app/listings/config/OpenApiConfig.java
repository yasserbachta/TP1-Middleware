package com.app.listings.config;

import org.springdoc.core.models.GroupedOpenApi;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.annotation.AnnotatedElementUtils;
import org.springframework.web.bind.annotation.RequestMapping;

/**
 * Two OpenAPI documents, one per contract (exercise.md Step 6b).
 * V1 and V2 share the same paths, so the groups are split on the
 * `version` attribute of each mapping, not on the path.
 */
@Configuration
public class OpenApiConfig {

    @Bean
    public GroupedOpenApi listingsV1() {
        return group("listings-v1", "Listings API V1", "1");
    }

    @Bean
    public GroupedOpenApi listingsV2() {
        return group("listings-v2", "Listings API V2", "2");
    }

    private GroupedOpenApi group(String name, String title, String version) {
        return GroupedOpenApi.builder()
                .group(name)
                .addOpenApiMethodFilter(method -> {
                    RequestMapping mapping = AnnotatedElementUtils.findMergedAnnotation(method, RequestMapping.class);
                    return mapping != null && version.equals(mapping.version());
                })
                .addOpenApiCustomizer(openApi -> openApi.getInfo().setTitle(title))
                .build();
    }
}
