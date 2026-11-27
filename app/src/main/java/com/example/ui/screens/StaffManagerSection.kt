package com.example.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.Key
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Phone
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.model.StaffMemberEntity
import com.example.data.model.StaffRole
import com.example.ui.theme.AlertRed
import com.example.ui.theme.CreamSurface
import com.example.ui.theme.DeepNavy
import com.example.ui.theme.EspressoText
import com.example.ui.theme.FreshGreen
import com.example.ui.theme.FreshGreenContainer
import com.example.ui.theme.MutedBrownText
import com.example.ui.theme.SoftButterYellow
import com.example.ui.theme.WarmBrown
import com.example.ui.theme.WarmCardSurface
import com.example.ui.theme.WarmOutline
import com.example.ui.theme.WhatsAppGreen
import com.example.util.WhatsAppFormatter

@Composable
fun StaffManagerCardContent(
    staffMembers: List<StaffMemberEntity>,
    currentStaffId: String,
    onAddClick: () -> Unit,
    onEditClick: (StaffMemberEntity) -> Unit,
    onDeleteStaff: (StaffMemberEntity) -> Unit
) {
    val context = LocalContext.current

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = "Add other Owners or Delivery Staff using their mobile number & PIN",
            style = MaterialTheme.typography.bodySmall,
            color = MutedBrownText,
            modifier = Modifier.weight(1f)
        )
        Spacer(modifier = Modifier.width(8.dp))
        OutlinedButton(
            onClick = onAddClick,
            shape = RoundedCornerShape(10.dp),
            modifier = Modifier.testTag("add_staff_button")
        ) {
            Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp))
            Spacer(modifier = Modifier.width(4.dp))
            Text("Add Member")
        }
    }

    Spacer(modifier = Modifier.height(10.dp))

    staffMembers.forEach { member ->
        val role = StaffRole.fromString(member.role)
        Surface(
            shape = RoundedCornerShape(14.dp),
            color = CreamSurface,
            border = BorderStroke(1.dp, WarmOutline),
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 4.dp)
                .testTag("staff_card_${member.id}")
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = member.name,
                            style = MaterialTheme.typography.titleSmall,
                            color = EspressoText
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = if (role == StaffRole.OWNER) SoftButterYellow else FreshGreenContainer
                        ) {
                            Text(
                                text = if (role == StaffRole.OWNER) "Owner" else "Staff",
                                style = MaterialTheme.typography.labelSmall,
                                color = if (role == StaffRole.OWNER) DeepNavy else FreshGreen,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = if (member.phoneNumber.isNotBlank()) {
                            "Mobile: +91 ${member.phoneNumber} • PIN: ${member.pin}"
                        } else {
                            "PIN: ${member.pin} (Owner account only)"
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = if (member.phoneNumber.isNotBlank()) WarmBrown else MutedBrownText
                    )
                    if (member.allowedEmail.isNotBlank()) {
                        Text(
                            text = "Locked to: ${member.allowedEmail}",
                            style = MaterialTheme.typography.labelSmall,
                            color = FreshGreen
                        )
                    }
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (member.phoneNumber.isNotBlank()) {
                        IconButton(
                            onClick = {
                                val url = WhatsAppFormatter.buildStaffInviteUrl(member)
                                runCatching {
                                    context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
                                }
                            }
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.Send,
                                contentDescription = "Send login info to ${member.name} on WhatsApp",
                                tint = WhatsAppGreen
                            )
                        }
                        IconButton(
                            onClick = {
                                val intent = Intent(Intent.ACTION_DIAL, Uri.parse("tel:${member.phoneNumber}"))
                                runCatching { context.startActivity(intent) }
                            }
                        ) {
                            Icon(
                                imageVector = Icons.Default.Call,
                                contentDescription = "Call ${member.name}",
                                tint = DeepNavy
                            )
                        }
                    }
                    IconButton(onClick = { onEditClick(member) }) {
                        Icon(
                            imageVector = Icons.Default.Edit,
                            contentDescription = "Edit ${member.name}",
                            tint = DeepNavy
                        )
                    }
                    if (member.id != currentStaffId) {
                        IconButton(onClick = { onDeleteStaff(member) }) {
                            Icon(
                                imageVector = Icons.Default.Delete,
                                contentDescription = "Delete ${member.name}",
                                tint = AlertRed
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun StaffEditorDialog(
    initial: StaffMemberEntity?,
    onDismiss: () -> Unit,
    onSave: (StaffMemberEntity, (Boolean, String?) -> Unit) -> Unit
) {
    var name by remember { mutableStateOf(initial?.name.orEmpty()) }
    var phoneNumber by remember { mutableStateOf(initial?.phoneNumber.orEmpty()) }
    var pin by remember { mutableStateOf(initial?.pin.orEmpty()) }
    var allowedEmail by remember { mutableStateOf(initial?.allowedEmail.orEmpty()) }
    var pinCustomized by remember { mutableStateOf(initial != null) }
    var role by remember {
        mutableStateOf(
            if (initial != null) StaffRole.fromString(initial.role) else StaffRole.STAFF
        )
    }
    var error by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = WarmCardSurface,
        title = {
            Text(
                text = if (initial == null) "Add Staff / Owner" else "Edit ${initial.name}",
                style = MaterialTheme.typography.titleLarge,
                color = DeepNavy
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "Select Role",
                    style = MaterialTheme.typography.labelLarge,
                    color = MutedBrownText
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    FilterChip(
                        selected = role == StaffRole.STAFF,
                        onClick = { role = StaffRole.STAFF },
                        label = { Text("Staff / Delivery") },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("staff_role_staff_chip")
                    )
                    FilterChip(
                        selected = role == StaffRole.OWNER,
                        onClick = { role = StaffRole.OWNER },
                        label = { Text("Owner") },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("staff_role_owner_chip")
                    )
                }

                OutlinedTextField(
                    value = name,
                    onValueChange = {
                        name = it
                        error = null
                    },
                    label = { Text("Full Name *") },
                    leadingIcon = { Icon(Icons.Default.Person, contentDescription = null) },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("staff_name_input")
                )

                OutlinedTextField(
                    value = phoneNumber,
                    onValueChange = { input ->
                        val digits = input.filter { it.isDigit() }.take(10)
                        phoneNumber = digits
                        error = null
                        if (!pinCustomized && digits.length == 10 && pin.isBlank()) {
                            pin = digits.takeLast(4)
                        }
                    },
                    label = { Text(if (initial == null) "Mobile Number (10 digits) *" else "Mobile Number (10 digits)") },
                    leadingIcon = { Icon(Icons.Default.Phone, contentDescription = null) },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("staff_phone_input")
                )

                OutlinedTextField(
                    value = pin,
                    onValueChange = { input ->
                        pin = input.filter { it.isDigit() }.take(6)
                        pinCustomized = true
                        error = null
                    },
                    label = { Text("Access PIN (4–6 digits) *") },
                    leadingIcon = { Icon(Icons.Default.Key, contentDescription = null) },
                    supportingText = {
                        Text("Used with Mobile No. for Staff/Co-Owner sign-in")
                    },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("staff_pin_input")
                )

                OutlinedTextField(
                    value = allowedEmail,
                    onValueChange = {
                        allowedEmail = it
                        error = null
                    },
                    label = { Text("Google Email (Optional, recommended)") },
                    leadingIcon = { Icon(Icons.Default.Email, contentDescription = null) },
                    supportingText = {
                        Text("Restricts this member's login strictly to their Google account")
                    },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("staff_email_input")
                )

                if (error != null) {
                    Text(
                        text = error!!,
                        style = MaterialTheme.typography.labelMedium,
                        color = AlertRed
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val trimmedEmail = allowedEmail.trim().lowercase()
                    when {
                        name.isBlank() -> error = "Please enter a name."
                        initial == null && phoneNumber.length < 10 ->
                            error = "Please enter a valid 10-digit mobile number."
                        phoneNumber.isNotEmpty() && phoneNumber.length < 10 ->
                            error = "Mobile number must be 10 digits."
                        pin.length < 4 ->
                            error = "Please enter a 4–6 digit PIN."
                        trimmedEmail.isNotEmpty() && (!trimmedEmail.contains("@") || !trimmedEmail.contains(".")) ->
                            error = "Please enter a valid Google email address."
                        else -> {
                            val entity = StaffMemberEntity(
                                id = initial?.id.orEmpty(),
                                name = name.trim(),
                                phoneNumber = phoneNumber.trim(),
                                pin = pin.trim(),
                                role = role.name,
                                allowedEmail = trimmedEmail
                            )
                            onSave(entity) { ok, err ->
                                if (ok) onDismiss() else error = err
                            }
                        }
                    }
                },
                colors = ButtonDefaults.buttonColors(containerColor = DeepNavy),
                modifier = Modifier.testTag("save_staff_button")
            ) {
                Text("Save")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        }
    )
}
