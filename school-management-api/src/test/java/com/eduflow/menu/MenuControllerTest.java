package com.eduflow.menu;

import com.eduflow.subscription.SubscriptionEntitlementService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.HashSet;
import java.util.Optional;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class MenuControllerTest {
    @Mock
    private MenuRepository menus;

    @Mock
    private SubscriptionEntitlementService entitlements;

    private MenuController controller;

    @BeforeEach
    void setUp() {
        controller = new MenuController(menus, entitlements);
    }

    @Test
    void updatesVisibilityForTheSelectedEligibleRole() {
        Menu menu = new Menu();
        menu.title = "Students";
        menu.roles = new HashSet<>(Set.of("ADMIN", "TEACHER"));
        when(menus.findById(9L)).thenReturn(Optional.of(menu));
        when(menus.save(menu)).thenReturn(menu);

        MenuController.MenuConfiguration result = controller.setVisibility(
                9L, new MenuController.MenuVisibilityRequest("TEACHER", false));

        assertFalse(result.roles().contains("TEACHER"));
        assertTrue(result.roles().contains("ADMIN"));
        verify(menus).save(menu);
    }

    @Test
    void preventsShowingAnAdminOnlyMenuToStudents() {
        Menu menu = new Menu();
        menu.title = "School Branding";
        menu.roles = new HashSet<>(Set.of("ADMIN"));
        when(menus.findById(11L)).thenReturn(Optional.of(menu));

        assertThrows(IllegalArgumentException.class, () -> controller.setVisibility(
                11L, new MenuController.MenuVisibilityRequest("STUDENT", true)));
    }

    @Test
    void keepsMenuManagementVisibleToAdmins() {
        Menu menu = new Menu();
        menu.title = "Menu Management";
        menu.roles = new HashSet<>(Set.of("ADMIN"));
        when(menus.findById(12L)).thenReturn(Optional.of(menu));

        assertThrows(IllegalArgumentException.class, () -> controller.setVisibility(
                12L, new MenuController.MenuVisibilityRequest("ADMIN", false)));
    }
}
