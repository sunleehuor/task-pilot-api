package com.company.ecommerce.security.matchers;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import com.company.ecommerce.common.annotations.security.Public;
import java.lang.reflect.Method;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.springframework.context.ApplicationContext;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.method.HandlerMethod;
import org.springframework.web.servlet.mvc.method.RequestMappingInfo;
import org.springframework.web.servlet.mvc.method.annotation.RequestMappingHandlerMapping;

class PublicEndpointRequestMatcherTest {

  @Test
  void matchesMethodAndClassAnnotatedPublicEndpoints() throws NoSuchMethodException {
    RequestMappingHandlerMapping mapping = mock(RequestMappingHandlerMapping.class);
    ApplicationContext applicationContext = mock(ApplicationContext.class);
    when(applicationContext.containsBean("requestMappingHandlerMapping")).thenReturn(true);
    when(applicationContext.getBean(
            "requestMappingHandlerMapping", RequestMappingHandlerMapping.class))
        .thenReturn(mapping);

    Method publicMethod = SampleController.class.getDeclaredMethod("publicEndpoint");
    Method privateMethod = SampleController.class.getDeclaredMethod("privateEndpoint");
    Method classPublicMethod = PublicController.class.getDeclaredMethod("openEndpoint");

    RequestMappingInfo publicInfo =
        RequestMappingInfo.paths("/api/v1/system-auth/login")
            .methods(org.springframework.web.bind.annotation.RequestMethod.POST)
            .build();
    RequestMappingInfo privateInfo =
        RequestMappingInfo.paths("/api/v1/system/users")
            .methods(org.springframework.web.bind.annotation.RequestMethod.GET)
            .build();
    RequestMappingInfo classPublicInfo =
        RequestMappingInfo.paths("/api/v1/public/{id}")
            .methods(org.springframework.web.bind.annotation.RequestMethod.GET)
            .build();

    SampleController sampleController = new SampleController();
    PublicController publicController = new PublicController();

    when(mapping.getHandlerMethods())
        .thenReturn(
            Map.of(
                publicInfo, new HandlerMethod(sampleController, publicMethod),
                privateInfo, new HandlerMethod(sampleController, privateMethod),
                classPublicInfo, new HandlerMethod(publicController, classPublicMethod)));

    PublicEndpointRequestMatcher matcher = new PublicEndpointRequestMatcher(applicationContext);

    assertThat(matcher.matches(new MockHttpServletRequest("POST", "/api/v1/system-auth/login")))
        .isTrue();
    assertThat(matcher.matches(new MockHttpServletRequest("GET", "/api/v1/system-auth/login")))
        .isFalse();
    assertThat(matcher.matches(new MockHttpServletRequest("GET", "/api/v1/system/users")))
        .isFalse();
    assertThat(matcher.matches(new MockHttpServletRequest("GET", "/api/v1/public/123"))).isTrue();
  }

  static class SampleController {
    @Public
    @PostMapping("/api/v1/system-auth/login")
    public void publicEndpoint() {}

    @GetMapping("/api/v1/system/users")
    public void privateEndpoint() {}
  }

  @Public
  @RequestMapping("/api/v1/public")
  static class PublicController {
    @GetMapping("/{id}")
    public void openEndpoint() {}
  }
}
