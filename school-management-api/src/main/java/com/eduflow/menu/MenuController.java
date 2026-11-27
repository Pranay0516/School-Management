package com.eduflow.menu;

import com.eduflow.subscription.PlanFeature;
import com.eduflow.subscription.SubscriptionEntitlementService;
import com.eduflow.tenant.TenantContext;
import jakarta.persistence.EntityNotFoundException;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

@RestController
@RequestMapping("/api/menus")
public class MenuController {
    private final MenuRepository menus;
    private final SubscriptionEntitlementService entitlements;

    public MenuController(MenuRepository menus, SubscriptionEntitlementService entitlements) {
        this.menus = menus;
        this.entitlements = entitlements;
    }

    @GetMapping
    @Transactional
    public List<MenuConfiguration> all() {
        Set<PlanFeature> enabledFeatures = entitlements.enabledFeatures(TenantContext.requireSchoolId());
        return ensureCatalog().stream()
                .map(menu -> withFeatureAvailability(menu, enabledFeatures))
                .toList();
    }

    @GetMapping("/my-access")
    @Transactional
    public List<String> myAccess(Authentication authentication) {
        String role = schoolRole(authentication);
        Set<PlanFeature> enabledFeatures = entitlements.enabledFeatures(TenantContext.requireSchoolId());
        return ensureCatalog().stream()
                .filter(MenuConfiguration::active)
                .filter(menu -> menu.roles().contains(role))
                .filter(menu -> menu.feature() == null || enabledFeatures.contains(menu.feature()))
                .map(MenuConfiguration::title)
                .toList();
    }

    @PutMapping("/{id}/visibility")
    @Transactional
    public MenuConfiguration setVisibility(
            @PathVariable Long id, @Valid @RequestBody MenuVisibilityRequest request) {
        Menu menu = menus.findById(id)
                .orElseThrow(() -> new EntityNotFoundException("Menu not found."));
        MenuCatalog.Definition definition = definition(menu.title);
        String role = request.role() == null ? "" : request.role().trim().toUpperCase();
        if (!definition.allowedRoles().contains(role)) {
            throw new IllegalArgumentException("This role cannot access that menu.");
        }
        if (!request.visible() && role.equals("ADMIN")
                && menu.title.equals("Menu Management")) {
            throw new IllegalArgumentException("Menu Management must remain visible to admins.");
        }

        Set<String> roles = new HashSet<>(menu.roles);
        if (request.visible()) {
            roles.add(role);
        } else {
            roles.remove(role);
        }
        menu.roles = roles;
        menus.save(menu);
        return configuration(menu, definition, true);
    }

    private List<MenuConfiguration> ensureCatalog() {
        TenantContext.requireSchoolId();
        List<Menu> existing = menus.findAll();
        List<MenuConfiguration> result = new ArrayList<>();
        for (int order = 0; order < MenuCatalog.ITEMS.size(); order++) {
            int displayOrder = order;
            MenuCatalog.Definition definition = MenuCatalog.ITEMS.get(order);
            Menu menu = existing.stream()
                    .filter(item -> item.title.equals(definition.title()))
                    .findFirst()
                    .orElseGet(() -> createMenu(definition, displayOrder));
            Set<String> roles = new HashSet<>(menu.roles);
            roles.retainAll(definition.allowedRoles());
            if (!roles.equals(menu.roles)) {
                menu.roles = roles;
                menu = menus.save(menu);
            }
            result.add(configuration(menu, definition, true));
        }
        return result;
    }

    private Menu createMenu(MenuCatalog.Definition definition, int order) {
        Menu menu = new Menu();
        menu.title = definition.title();
        menu.route = definition.route();
        menu.icon = definition.icon();
        menu.category = definition.category();
        menu.displayOrder = order;
        menu.active = true;
        menu.roles = new HashSet<>(definition.allowedRoles());
        return menus.save(menu);
    }

    private MenuConfiguration withFeatureAvailability(
            MenuConfiguration menu, Set<PlanFeature> enabledFeatures) {
        boolean available = menu.feature() == null || enabledFeatures.contains(menu.feature());
        return new MenuConfiguration(menu.id(), menu.title(), menu.active(),
                menu.roles(), menu.allowedRoles(), menu.feature(), available);
    }

    private static MenuConfiguration configuration(
            Menu menu, MenuCatalog.Definition definition, boolean featureAvailable) {
        return new MenuConfiguration(menu.id, menu.title, menu.active,
                Set.copyOf(menu.roles), definition.allowedRoles(),
                definition.feature(), featureAvailable);
    }

    private static MenuCatalog.Definition definition(String title) {
        return MenuCatalog.ITEMS.stream()
                .filter(item -> item.title().equals(title))
                .findFirst()
                .orElseThrow(() -> new EntityNotFoundException("Menu is not configurable."));
    }

    private static String schoolRole(Authentication authentication) {
        if (authentication == null || !authentication.isAuthenticated()) {
            throw new AccessDeniedException("Sign-in is required.");
        }
        return authentication.getAuthorities().stream()
                .map(authority -> authority.getAuthority())
                .filter(authority -> authority.startsWith("ROLE_"))
                .map(authority -> authority.substring("ROLE_".length()))
                .filter(role -> Set.of("ADMIN", "TEACHER", "STUDENT").contains(role))
                .findFirst()
                .orElseThrow(() -> new AccessDeniedException("A school role is required."));
    }

    public record MenuConfiguration(
            Long id, String title, boolean active, Set<String> roles, Set<String> allowedRoles,
            PlanFeature feature, boolean featureAvailable) {}

    public record MenuVisibilityRequest(
            @NotBlank @Pattern(regexp = "ADMIN|TEACHER|STUDENT|PARENT") String role,
            @NotNull Boolean visible) {}
}
