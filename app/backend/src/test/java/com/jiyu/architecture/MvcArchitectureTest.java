package com.jiyu.architecture;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import org.junit.jupiter.api.Test;

/**
 * 当前源码树的 MVC 包路径和依赖方向门禁。
 *
 * <p>项目已有 JUnit，因此这里使用源码和 XML 文本检查，不新增架构测试框架。检查完整文件内容，
 * 包含全限定类名和静态 import；它能发现源码级引用，但不是字节码依赖分析，生成类、反射、注解处理器
 * 输出以及隐藏在外部二进制中的依赖不在检查边界内。
 */
class MvcArchitectureTest {
    private static final Path MAIN_JAVA = Path.of("src/main/java");
    private static final Path MAIN_RESOURCES = Path.of("src/main/resources");
    private static final Pattern PACKAGE = Pattern.compile("(?m)^\\s*package\\s+([\\w.]+)\\s*;");
    private static final Pattern XML_PROJECT_ATTRIBUTE = Pattern.compile(
            "(?i)(?:namespace|type|resultType|javaType)\\s*=\\s*\"([^\"]+)\"");
    private static final Pattern PROJECT_TYPE = Pattern.compile("com\\.jiyu\\.[A-Za-z0-9_$.]+(?:\\.[A-Za-z0-9_]+)*");
    private static final Set<String> JAVA_ALIASES = Set.of("byte", "short", "int", "long", "float", "double", "boolean", "char",
            "string", "java.lang.String", "java.lang.Integer", "java.lang.Long", "java.lang.Boolean",
            "java.time.Instant", "java.time.LocalDate", "java.time.LocalDateTime");
    private static final String BUSINESS_MODULES = "admin|ai|auth|cart|community|intent|interaction|media|order|product|user";
    private static final Pattern BUSINESS_MAPPER_REFERENCE = Pattern.compile(
            "(?s).*com\\.jiyu\\.(" + BUSINESS_MODULES + ")\\.mapper\\.[A-Za-z0-9_$.]+.*");
    private static final Pattern BUSINESS_WEB_REFERENCE = Pattern.compile(
            "(?s).*com\\.jiyu\\.(" + BUSINESS_MODULES + ")\\.(controller|web)\\.[A-Za-z0-9_$.]+.*");
    private static final Pattern BUSINESS_SERVICE_OR_CONTROLLER_REFERENCE = Pattern.compile(
            "(?s).*com\\.jiyu\\.(" + BUSINESS_MODULES + ")\\.(service|controller|web)\\.[A-Za-z0-9_$.]+.*");

    @Test
    void packageAndDirectoryAndLegacyLayerRulesHold() throws IOException {
        List<String> violations = new ArrayList<>();
        Files.walk(MAIN_JAVA).filter(path -> path.toString().endsWith(".java")).forEach(path -> {
            String text = read(path);
            Matcher packageMatcher = PACKAGE.matcher(text);
            if (!packageMatcher.find()) {
                violations.add(path + ": missing package declaration");
                return;
            }
            String relative = MAIN_JAVA.relativize(path).toString().replace('\\', '/');
            String expected = relative.substring(0, relative.lastIndexOf('/')).replace('/', '.');
            if (!expected.equals(packageMatcher.group(1))) {
                violations.add(path + ": package=" + packageMatcher.group(1) + ", expected=" + expected);
            }
            if (text.matches("(?s).*com\\.jiyu\\.(" + BUSINESS_MODULES + ")\\.(application|domain|infrastructure|web)(\\.|;|\\$).*")) {
                violations.add(path + ": legacy business package reference");
            }
        });
        assertTrue(violations.isEmpty(), String.join("\n", violations));
    }

    @Test
    void controllersServicesAndPersistenceHaveOneWayDependencies() throws IOException {
        List<String> violations = new ArrayList<>();
        Files.walk(MAIN_JAVA).filter(path -> path.toString().endsWith(".java")).forEach(path -> {
            String text = read(path);
            String packageName = packageName(text);
            if (violatesOneWayDependency(packageName, text)) {
                violations.add(path + ": forbidden MVC dependency");
            }
        });
        assertTrue(violations.isEmpty(), String.join("\n", violations));
    }

    @Test
    void dependencyRulesHaveCommonWebAndBusinessLayerExamples() {
        assertFalse(violatesOneWayDependency("com.jiyu.product.service", "import com.jiyu.common.web.PageResult;"));
        assertFalse(violatesOneWayDependency("com.jiyu.product.entity", "import com.jiyu.common.web.ApiResponse;"));
        assertFalse(violatesOneWayDependency("com.jiyu.product.controller", "import com.jiyu.common.web.PageResult;"));
        assertTrue(violatesOneWayDependency("com.jiyu.product.service", "import com.jiyu.product.controller.ProductController;"));
        assertTrue(violatesOneWayDependency("com.jiyu.product.service", "import com.jiyu.product.web.ProductController;"));
        assertTrue(violatesOneWayDependency("com.jiyu.product.entity", "import com.jiyu.product.service.ProductService;"));
        assertTrue(violatesOneWayDependency("com.jiyu.product.controller", "import com.jiyu.product.mapper.ProductMapper;"));
    }

    @Test
    void xmlProjectTypesResolveAndAliasesAreAllowed() throws IOException {
        List<String> violations = new ArrayList<>();
        Files.walk(MAIN_RESOURCES).filter(path -> path.toString().endsWith(".xml")).forEach(path -> {
            String text = read(path);
            Matcher attributes = XML_PROJECT_ATTRIBUTE.matcher(text);
            while (attributes.find()) {
                String value = attributes.group(1).trim();
                if (JAVA_ALIASES.contains(value) || !value.startsWith("com.jiyu.")) {
                    continue;
                }
                if (!resolvesProjectType(value)) {
                    violations.add(path + ": unresolved project XML type " + value);
                }
            }
            Matcher allProjectTypes = PROJECT_TYPE.matcher(text);
            while (allProjectTypes.find()) {
                String value = allProjectTypes.group();
                if (!resolvesProjectType(value)) {
                    violations.add(path + ": unresolved project XML FQCN " + value);
                }
            }
        });
        assertTrue(violations.isEmpty(), String.join("\n", new HashSet<>(violations)));
    }

    @Test
    void xmlTypeResolverHasTopLevelNestedMissingAndAliasExamples() {
        assertTrue(resolvesProjectType("com.jiyu.ai.dto.AiDtos"));
        assertTrue(resolvesProjectType("com.jiyu.ai.dto.AiDtos.StatusView"));
        assertTrue(resolvesProjectType("com.jiyu.ai.dto.AiDtos$StatusView"));
        assertFalse(resolvesProjectType("com.jiyu.ai.dto.AiDtos.DoesNotExist"));
        assertFalse(resolvesProjectType("com.jiyu.ai.dto.AiDtos$DoesNotExist"));
        assertTrue(JAVA_ALIASES.contains("java.lang.String"));
        assertTrue(JAVA_ALIASES.contains("int"));
    }

    @Test
    void firstCrossModuleBoundariesDoNotReferenceForeignMappers() throws IOException {
        List<String> violations = new ArrayList<>();
        try (var files = Files.walk(MAIN_JAVA)) {
            files.filter(path -> path.toString().endsWith(".java")).forEach(path -> {
                String text = read(path);
                if (violatesFirstModuleBoundary(packageName(text), text))
                    violations.add(path + ": forbidden cross-module mapper dependency");
                if (violatesAccountModuleBoundary(packageName(text), text))
                    violations.add(path + ": forbidden auth/admin user mapper dependency");
                // MeService 的个人中心聚合留待后续轮次，本轮只保留这一具体类的例外。
                if (!path.equals(MAIN_JAVA.resolve("com/jiyu/interaction/service/MeService.java"))
                        && violatesInteractionModuleBoundary(packageName(text), text))
                    violations.add(path + ": forbidden interaction mapper dependency");
            });
        }
        assertTrue(violations.isEmpty(), String.join("\n", violations));
    }

    @Test
    void firstModuleBoundaryExamplesAllowOwnMapperAndRejectForeignFqcn() {
        assertFalse(violatesFirstModuleBoundary("com.jiyu.cart.service", "import com.jiyu.cart.mapper.CartItemMapper;"));
        assertTrue(violatesFirstModuleBoundary("com.jiyu.cart.service", "import com.jiyu.product.mapper.ProductMapper;"));
        assertTrue(violatesFirstModuleBoundary("com.jiyu.order.service", "com.jiyu.cart.mapper.CartItemMapper mapper;"));
        assertTrue(violatesFirstModuleBoundary("com.jiyu.intent.service", "import static com.jiyu.product.mapper.ProductMapper.member;"));
        assertTrue(violatesFirstModuleBoundary("com.jiyu.community.service", "import com.jiyu.user.mapper.UserMapper;"));
        assertFalse(violatesFirstModuleBoundary("com.jiyu.community.service", "import com.jiyu.user.service.UserAccountService;"));
    }

    @Test
    void interactionBoundaryAllowsServicesAndOwnMappersButRejectsForeignMappers() {
        String owner = "com.jiyu.interaction.service";
        assertFalse(violatesInteractionModuleBoundary(owner, "import com.jiyu.interaction.mapper.FavoriteMapper;"));
        assertFalse(violatesInteractionModuleBoundary(owner, "import com.jiyu.community.service.PostCounterService;"));
        assertFalse(violatesInteractionModuleBoundary(owner, "import com.jiyu.product.service.ProductAvailabilityService;"));
        assertTrue(violatesInteractionModuleBoundary(owner, "import com.jiyu.community.mapper.PostMapper;"));
        assertTrue(violatesInteractionModuleBoundary(owner, "import static com.jiyu.community.mapper.ArticleMapper.member;"));
        assertTrue(violatesInteractionModuleBoundary(owner, "com.jiyu.product.mapper.ProductMapper mapper;"));
        assertFalse(violatesInteractionModuleBoundary("com.jiyu.community.service", "import com.jiyu.community.mapper.PostMapper;"));
    }

    private static boolean violatesInteractionModuleBoundary(String owner, String text) {
        return owner.matches("com\\.jiyu\\.interaction\\.service(?:\\..*)?")
                && Pattern.compile("com\\.jiyu\\.(community|product)\\.mapper\\.").matcher(text).find();
    }

    @Test
    void authAndAdminUseAccountServiceInsteadOfUserMapper() {
        assertFalse(violatesAccountModuleBoundary("com.jiyu.auth.service", "import com.jiyu.user.service.UserAccountService;"));
        assertFalse(violatesAccountModuleBoundary("com.jiyu.admin.service", "import com.jiyu.admin.mapper.AdminUserQueryMapper;"));
        assertFalse(violatesAccountModuleBoundary("com.jiyu.user.service", "import com.jiyu.user.mapper.UserMapper;"));
        assertTrue(violatesAccountModuleBoundary("com.jiyu.auth.service", "import com.jiyu.user.mapper.UserMapper;"));
        assertTrue(violatesAccountModuleBoundary("com.jiyu.admin.service", "com.jiyu.user.mapper.UserMapper mapper;"));
        assertTrue(violatesAccountModuleBoundary("com.jiyu.auth.service.internal", "import static com.jiyu.user.mapper.UserMapper.member;"));
    }

    private static boolean violatesAccountModuleBoundary(String owner, String text) {
        return owner.matches("com\\.jiyu\\.(auth|admin)\\.service(?:\\..*)?")
                && Pattern.compile("com\\.jiyu\\.user\\.mapper\\.").matcher(text).find();
    }

    private static boolean violatesFirstModuleBoundary(String owner, String text) {
        // 购物车自身 Mapper 仍允许；本批只禁止指定跨模块引用，含静态 import 和内联 FQCN。
        if (owner.matches("com\\.jiyu\\.(cart|order|intent)\\.service(?:\\..*)?")) {
            String foreign = owner.startsWith("com.jiyu.cart.") ? "product" : "product|cart";
            return Pattern.compile("com\\.jiyu\\.(" + foreign + ")\\.mapper\\.").matcher(text).find();
        }
        return owner.matches("com\\.jiyu\\.community\\.service(?:\\..*)?")
                && Pattern.compile("com\\.jiyu\\.user\\.mapper\\.").matcher(text).find();
    }

    private static boolean violatesOneWayDependency(String packageName, String text) {
        if (packageName.endsWith(".controller") && BUSINESS_MAPPER_REFERENCE.matcher(text).matches()) {
            return true;
        }
        if (packageName.endsWith(".service") && BUSINESS_WEB_REFERENCE.matcher(text).matches()) {
            return true;
        }
        return (packageName.endsWith(".entity") || packageName.endsWith(".projection"))
                && BUSINESS_SERVICE_OR_CONTROLLER_REFERENCE.matcher(text).matches();
    }

    private static boolean resolvesProjectType(String fqcn) {
        ClassLoader loader = MvcArchitectureTest.class.getClassLoader();
        for (String candidate : binaryTypeCandidates(fqcn)) {
            try {
                Class.forName(candidate, false, loader);
                return true;
            } catch (ClassNotFoundException ignored) {
                // 继续尝试将源代码风格的嵌套名称转换后的候选类名。
            }
        }
        return false;
    }

    private static List<String> binaryTypeCandidates(String fqcn) {
        List<String> candidates = new ArrayList<>();
        candidates.add(fqcn);
        for (int dot = fqcn.lastIndexOf('.'); dot > 0; dot = fqcn.lastIndexOf('.', dot - 1)) {
            candidates.add(fqcn.substring(0, dot) + fqcn.substring(dot).replace('.', '$'));
        }
        return candidates;
    }

    private static String packageName(String text) {
        Matcher matcher = PACKAGE.matcher(text);
        return matcher.find() ? matcher.group(1) : "";
    }

    private static String read(Path path) {
        try {
            return Files.readString(path);
        } catch (IOException exception) {
            throw new IllegalStateException("Cannot read " + path, exception);
        }
    }
}
