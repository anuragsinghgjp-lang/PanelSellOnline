package com.example

import com.example.data.model.AccountStatus
import com.example.data.model.Product
import com.example.data.model.ProductAvailability
import com.example.data.model.StaffPermission
import com.example.data.model.UserProfile
import com.example.data.model.UserRole
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ExampleUnitTest {

  @Test
  fun suspendedUserHasNoEffectivePermissions() {
    val owner = UserProfile(
      uid = "u1",
      role = UserRole.OWNER.name,
      accountStatus = AccountStatus.SUSPENDED.name,
      permissions = StaffPermission.entries.map { it.name }
    )
    assertTrue(owner.effectivePermissions().isEmpty())
    assertFalse(owner.hasPermission(StaffPermission.MANAGE_PRODUCTS))
  }

  @Test
  fun adminHasAllPermissionsExceptManageRoles() {
    val admin = UserProfile(
      uid = "u2",
      role = UserRole.ADMIN.name,
      accountStatus = AccountStatus.ACTIVE.name
    )
    assertTrue(admin.hasPermission(StaffPermission.MANAGE_PRODUCTS))
    assertTrue(admin.hasPermission(StaffPermission.MANAGE_SETTINGS))
    assertFalse(admin.hasPermission(StaffPermission.MANAGE_ROLES))
  }

  @Test
  fun customStaffUsesExplicitPermissionList() {
    val seller = UserProfile(
      uid = "u3",
      role = UserRole.SELLER.name,
      permissions = listOf(StaffPermission.MANAGE_PRODUCTS.name, StaffPermission.VIEW_ANALYTICS.name)
    )
    assertTrue(seller.hasPermission(StaffPermission.MANAGE_PRODUCTS))
    assertTrue(seller.hasPermission(StaffPermission.VIEW_ANALYTICS))
    assertFalse(seller.hasPermission(StaffPermission.MANAGE_SETTINGS))
  }

  @Test
  fun productAllImagesDeduplicatesPrimaryAndGallery() {
    val product = Product(
      id = "p1",
      imageData = "preset:cloud",
      galleryImages = listOf("preset:cloud", "preset:security", "")
    )
    assertEquals(listOf("preset:cloud", "preset:security"), product.allImages())
    assertEquals(ProductAvailability.AVAILABLE, product.parsedAvailability)
  }
}
