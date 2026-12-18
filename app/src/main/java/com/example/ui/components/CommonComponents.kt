package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AdminPanelSettings
import androidx.compose.material.icons.rounded.Block
import androidx.compose.material.icons.rounded.Build
import androidx.compose.material.icons.rounded.Dashboard
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.data.model.AnnouncementPriority
import com.example.data.model.EnquiryStatus
import com.example.data.model.ProductAvailability
import com.example.data.model.StoreSettings
import com.example.data.model.UserRole
import com.example.ui.theme.CyberCyan
import com.example.ui.theme.CyberCyanContainer
import com.example.ui.theme.ElectricPurple
import com.example.ui.theme.ElectricPurpleBright
import com.example.ui.theme.ElectricPurpleContainer
import com.example.ui.theme.ObsidianOutline
import com.example.ui.theme.ObsidianSurface
import com.example.ui.theme.ObsidianSurfaceHigh
import com.example.ui.theme.ObsidianVoid
import com.example.ui.theme.StatusAmber
import com.example.ui.theme.StatusAmberBg
import com.example.ui.theme.StatusCrimson
import com.example.ui.theme.StatusCrimsonBg
import com.example.ui.theme.StatusEmerald
import com.example.ui.theme.StatusEmeraldBg
import com.example.ui.theme.TextSecondary
import com.example.util.ImageUtils
import java.text.NumberFormat
import java.util.Locale

fun formatPrice(price: Double, currency: String = "INR"): String {
    val cleanCurrency = currency.uppercase().ifBlank { "INR" }
    return if (cleanCurrency == "INR") {
        val formatter = NumberFormat.getNumberInstance(Locale("en", "IN")).apply {
            maximumFractionDigits = if (price % 1.0 == 0.0) 0 else 2
        }
        "₹${formatter.format(price)}"
    } else {
        val symbol = when (cleanCurrency) {
            "USD" -> "$"
            "EUR" -> "€"
            "GBP" -> "£"
            else -> "$cleanCurrency "
        }
        val formatter = NumberFormat.getNumberInstance(Locale.US).apply {
            maximumFractionDigits = if (price % 1.0 == 0.0) 0 else 2
        }
        "$symbol${formatter.format(price)}"
    }
}

@Composable
fun PanelImage(
    imageData: String?,
    contentDescription: String,
    modifier: Modifier = Modifier,
    contentScale: ContentScale = ContentScale.Crop
) {
    val presetRes = remember(imageData) { ImageUtils.presetDrawableRes(imageData) }
    val decodedBitmap = remember(imageData) { ImageUtils.decodeBase64Bitmap(imageData) }

    when {
        presetRes != null -> {
            Image(
                painter = painterResource(id = presetRes),
                contentDescription = contentDescription,
                modifier = modifier,
                contentScale = contentScale
            )
        }
        decodedBitmap != null -> {
            Image(
                bitmap = decodedBitmap.asImageBitmap(),
                contentDescription = contentDescription,
                modifier = modifier,
                contentScale = contentScale
            )
        }
        !imageData.isNullOrBlank() && (imageData.startsWith("http://") || imageData.startsWith("https://")) -> {
            AsyncImage(
                model = imageData,
                contentDescription = contentDescription,
                modifier = modifier,
                contentScale = contentScale
            )
        }
        else -> {
            Box(
                modifier = modifier.background(
                    Brush.linearGradient(
                        listOf(ObsidianSurfaceHigh, ElectricPurpleContainer)
                    )
                ),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.Dashboard,
                    contentDescription = contentDescription,
                    tint = ElectricPurpleBright,
                    modifier = Modifier.size(36.dp)
                )
            }
        }
    }
}

@Composable
fun StatusBadge(
    label: String,
    color: Color,
    backgroundColor: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        color = backgroundColor,
        shape = RoundedCornerShape(8.dp),
        border = BorderStroke(1.dp, color.copy(alpha = 0.35f))
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = color,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
        )
    }
}

@Composable
fun AvailabilityBadge(availability: ProductAvailability, modifier: Modifier = Modifier) {
    val (color, bg) = when (availability) {
        ProductAvailability.AVAILABLE -> StatusEmerald to StatusEmeraldBg
        ProductAvailability.OUT_OF_STOCK -> StatusCrimson to StatusCrimsonBg
        ProductAvailability.COMING_SOON -> CyberCyan to CyberCyanContainer
        ProductAvailability.HIDDEN -> TextSecondary to ObsidianSurfaceHigh
    }
    StatusBadge(label = availability.displayName, color = color, backgroundColor = bg, modifier = modifier)
}

@Composable
fun RoleBadge(role: UserRole, modifier: Modifier = Modifier) {
    val (color, bg) = when (role) {
        UserRole.OWNER -> ElectricPurpleBright to ElectricPurpleContainer
        UserRole.CO_OWNER -> ElectricPurpleBright to ElectricPurpleContainer
        UserRole.ADMIN -> CyberCyan to CyberCyanContainer
        UserRole.MODERATOR -> StatusAmber to StatusAmberBg
        UserRole.SELLER -> StatusEmerald to StatusEmeraldBg
        UserRole.SUPPORT_STAFF -> StatusEmerald to StatusEmeraldBg
        UserRole.CUSTOMER -> TextSecondary to ObsidianSurfaceHigh
    }
    StatusBadge(label = role.displayName, color = color, backgroundColor = bg, modifier = modifier)
}

@Composable
fun EnquiryStatusBadge(status: EnquiryStatus, modifier: Modifier = Modifier) {
    val (color, bg) = when (status) {
        EnquiryStatus.OPEN -> CyberCyan to CyberCyanContainer
        EnquiryStatus.IN_PROGRESS -> ElectricPurpleBright to ElectricPurpleContainer
        EnquiryStatus.WAITING_FOR_CUSTOMER -> StatusAmber to StatusAmberBg
        EnquiryStatus.RESOLVED -> StatusEmerald to StatusEmeraldBg
        EnquiryStatus.CLOSED -> TextSecondary to ObsidianSurfaceHigh
    }
    StatusBadge(label = status.displayName, color = color, backgroundColor = bg, modifier = modifier)
}

@Composable
fun AnnouncementPriorityBadge(priority: AnnouncementPriority, modifier: Modifier = Modifier) {
    val (color, bg) = when (priority) {
        AnnouncementPriority.INFO -> CyberCyan to CyberCyanContainer
        AnnouncementPriority.IMPORTANT -> ElectricPurpleBright to ElectricPurpleContainer
        AnnouncementPriority.ALERT -> StatusCrimson to StatusCrimsonBg
    }
    StatusBadge(label = priority.displayName, color = color, backgroundColor = bg, modifier = modifier)
}

@Composable
fun StatTile(
    title: String,
    value: String,
    icon: ImageVector,
    accentColor: Color = ElectricPurpleBright,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier,
        colors = CardDefaults.cardColors(containerColor = ObsidianSurface),
        border = BorderStroke(1.dp, ObsidianOutline),
        shape = RoundedCornerShape(16.dp)
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                Box(
                    modifier = Modifier
                        .size(34.dp)
                        .clip(CircleShape)
                        .background(accentColor.copy(alpha = 0.14f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = title,
                        tint = accentColor,
                        modifier = Modifier.size(18.dp)
                    )
                }
                Text(
                    text = value,
                    style = MaterialTheme.typography.headlineMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                    fontWeight = FontWeight.Bold
                )
            }
            Spacer(Modifier.height(10.dp))
            Text(
                text = title,
                style = MaterialTheme.typography.bodySmall,
                color = TextSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
fun EmptyStateCard(
    icon: ImageVector,
    title: String,
    subtitle: String,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = ObsidianSurface),
        border = BorderStroke(1.dp, ObsidianOutline),
        shape = RoundedCornerShape(20.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(28.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Box(
                modifier = Modifier
                    .size(56.dp)
                    .clip(CircleShape)
                    .background(ElectricPurpleContainer),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = title,
                    tint = ElectricPurpleBright,
                    modifier = Modifier.size(28.dp)
                )
            }
            Spacer(Modifier.height(14.dp))
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface,
                textAlign = TextAlign.Center
            )
            Spacer(Modifier.height(6.dp))
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodyMedium,
                color = TextSecondary,
                textAlign = TextAlign.Center
            )
        }
    }
}

@Composable
fun MaintenanceOverlayScreen(
    settings: StoreSettings,
    isStaff: Boolean,
    onOpenStaffHub: () -> Unit,
    onSignOut: () -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianVoid)
            .padding(24.dp),
        contentAlignment = Alignment.Center
    ) {
        Card(
            modifier = Modifier.widthIn(max = 460.dp).fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = ObsidianSurface),
            border = BorderStroke(1.dp, ElectricPurple.copy(alpha = 0.4f)),
            shape = RoundedCornerShape(24.dp)
        ) {
            Column(
                modifier = Modifier.padding(28.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Box(
                    modifier = Modifier
                        .size(64.dp)
                        .clip(CircleShape)
                        .background(StatusAmberBg),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Build,
                        contentDescription = "Maintenance Mode",
                        tint = StatusAmber,
                        modifier = Modifier.size(32.dp)
                    )
                }
                Spacer(Modifier.height(16.dp))
                Text(
                    text = "${settings.appName} Maintenance",
                    style = MaterialTheme.typography.headlineMedium,
                    textAlign = TextAlign.Center
                )
                Spacer(Modifier.height(10.dp))
                Text(
                    text = settings.maintenanceMessage.ifBlank {
                        "We are currently deploying upgrades. Please check back shortly."
                    },
                    style = MaterialTheme.typography.bodyMedium,
                    color = TextSecondary,
                    textAlign = TextAlign.Center
                )
                Spacer(Modifier.height(24.dp))
                if (isStaff) {
                    Button(
                        onClick = onOpenStaffHub,
                        modifier = Modifier.fillMaxWidth().height(50.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = ElectricPurple)
                    ) {
                        Icon(Icons.Rounded.AdminPanelSettings, contentDescription = null)
                        Spacer(Modifier.width(8.dp))
                        Text("Open Staff / Admin Hub")
                    }
                    Spacer(Modifier.height(10.dp))
                }
                OutlinedButton(
                    onClick = onSignOut,
                    modifier = Modifier.fillMaxWidth().height(48.dp)
                ) {
                    Text("Sign Out")
                }
            }
        }
    }
}

@Composable
fun SuspendedAccountScreen(onSignOut: () -> Unit) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianVoid)
            .padding(24.dp),
        contentAlignment = Alignment.Center
    ) {
        Card(
            modifier = Modifier.widthIn(max = 460.dp).fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = ObsidianSurface),
            border = BorderStroke(1.dp, StatusCrimson.copy(alpha = 0.5f)),
            shape = RoundedCornerShape(24.dp)
        ) {
            Column(
                modifier = Modifier.padding(28.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Box(
                    modifier = Modifier
                        .size(64.dp)
                        .clip(CircleShape)
                        .background(StatusCrimsonBg),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Block,
                        contentDescription = "Suspended",
                        tint = StatusCrimson,
                        modifier = Modifier.size(32.dp)
                    )
                }
                Spacer(Modifier.height(16.dp))
                Text(
                    text = "Account Suspended",
                    style = MaterialTheme.typography.headlineMedium,
                    textAlign = TextAlign.Center
                )
                Spacer(Modifier.height(8.dp))
                Text(
                    text = "Your access to Panel Store has been temporarily suspended by an administrator.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = TextSecondary,
                    textAlign = TextAlign.Center
                )
                Spacer(Modifier.height(24.dp))
                Button(
                    onClick = onSignOut,
                    modifier = Modifier.fillMaxWidth().height(48.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = StatusCrimson)
                ) {
                    Text("Sign Out")
                }
            }
        }
    }
}
