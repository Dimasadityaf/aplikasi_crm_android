package com.example.ui.components

import android.util.Patterns
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.Link
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.CompanyEntity
import com.example.data.model.CustomerType
import com.example.data.model.PipelineStage
import com.example.data.model.SampleIndustries
import com.example.ui.theme.*

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CompanyFormBottomSheet(
    company: CompanyEntity?,
    onDismiss: () -> Unit,
    onSave: (
        id: Long,
        name: String,
        customerType: CustomerType,
        picName: String,
        email: String,
        phone: String,
        address: String,
        industry: String,
        status: PipelineStage,
        website: String,
        notes: String,
        dealValue: Long
    ) -> Unit
) {
    var name by rememberSaveable(company) { mutableStateOf(company?.name ?: "") }
    var isCustomer by rememberSaveable(company) { mutableStateOf(company?.type == CustomerType.CUSTOMER) }
    var picName by rememberSaveable(company) { mutableStateOf(company?.picName ?: "") }
    var email by rememberSaveable(company) { mutableStateOf(company?.email ?: "") }
    var phone by rememberSaveable(company) { mutableStateOf(company?.phone ?: "") }
    var address by rememberSaveable(company) { mutableStateOf(company?.address ?: "") }
    var industry by rememberSaveable(company) { mutableStateOf(company?.industry ?: "Manufaktur & Fabrikasi") }
    var status by rememberSaveable(company) { mutableStateOf(company?.stage ?: PipelineStage.BELUM_DIHUBUNGI) }
    var website by rememberSaveable(company) { mutableStateOf(company?.website ?: "") }
    var notes by rememberSaveable(company) { mutableStateOf(company?.notes ?: "") }
    var dealValue by rememberSaveable(company) { mutableStateOf(company?.dealValue ?: 0L) }

    var industryDropdownOpen by rememberSaveable { mutableStateOf(false) }
    var statusDropdownOpen by rememberSaveable { mutableStateOf(false) }
    var nameError by rememberSaveable { mutableStateOf(false) }
    var emailError by rememberSaveable { mutableStateOf(false) }
    var phoneError by rememberSaveable { mutableStateOf(false) }

    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        shape = RoundedCornerShape(topStart = 32.dp, topEnd = 32.dp),
        containerColor = Color(0xFFFBF8F2),
        dragHandle = {
            Box(
                modifier = Modifier
                    .padding(vertical = 12.dp)
                    .width(42.dp)
                    .height(5.dp)
                    .clip(RoundedCornerShape(3.dp))
                    .background(Color.Black.copy(alpha = 0.2f))
            )
        }
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 24.dp)
                .padding(bottom = 36.dp)
                .testTag("company_form_sheet")
        ) {
            // Header Title: "Tambah / Edit Data"
            Text(
                text = "Tambah / Edit Data",
                style = MaterialTheme.typography.titleLarge.copy(
                    fontWeight = FontWeight.Bold,
                    fontSize = 20.sp
                ),
                color = MockupTextDark
            )

            Spacer(modifier = Modifier.height(18.dp))

            // Customer Toggle Row: "Calon Customer"  [Switch]  "Customer"
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Calon Customer",
                    style = MaterialTheme.typography.bodyMedium.copy(
                        fontWeight = if (!isCustomer) FontWeight.Bold else FontWeight.Normal,
                        fontSize = 13.5.sp
                    ),
                    color = if (!isCustomer) MockupTextDark else MockupTextSecondary
                )
                Spacer(modifier = Modifier.width(12.dp))
                Switch(
                    checked = isCustomer,
                    onCheckedChange = { isCustomer = it },
                    colors = SwitchDefaults.colors(
                        checkedThumbColor = Color.White,
                        checkedTrackColor = Color.Black,
                        uncheckedThumbColor = Color.White,
                        uncheckedTrackColor = Color(0xFFC7C5BF)
                    )
                )
                Spacer(modifier = Modifier.width(12.dp))
                Text(
                    text = "Customer",
                    style = MaterialTheme.typography.bodyMedium.copy(
                        fontWeight = if (isCustomer) FontWeight.Bold else FontWeight.Normal,
                        fontSize = 13.5.sp
                    ),
                    color = if (isCustomer) MockupTextDark else MockupTextSecondary
                )
            }

            Spacer(modifier = Modifier.height(18.dp))

            // 1. Input: Nama PT
            MockupOutlinedField(
                value = name,
                onValueChange = {
                    name = it
                    if (it.isNotBlank()) nameError = false
                },
                placeholder = "Nama PT",
                isError = nameError,
                testTag = "form_company_name_input"
            )

            Spacer(modifier = Modifier.height(12.dp))

            // 2. Input: Nama Purchasing / PIC
            MockupOutlinedField(
                value = picName,
                onValueChange = { picName = it },
                label = "Nama Purchasing / PIC",
                placeholder = "Nama PIC / Purchasing",
                testTag = "form_pic_name_input"
            )

            Spacer(modifier = Modifier.height(12.dp))

            // 3. Input: Alamat Email
            MockupOutlinedField(
                value = email,
                onValueChange = {
                    email = it
                    if (it.isBlank() || Patterns.EMAIL_ADDRESS.matcher(it.trim()).matches()) emailError = false
                },
                label = "Alamat Email",
                placeholder = "email@perusahaan.com",
                isError = emailError,
                testTag = "form_email_input"
            )

            if (emailError) {
                Text(
                    text = "Format email tidak valid",
                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.sp),
                    color = MaterialTheme.colorScheme.error,
                    modifier = Modifier.padding(start = 18.dp, top = 4.dp)
                )
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Input: Nomor Telepon
            MockupOutlinedField(
                value = phone,
                onValueChange = { input ->
                    val filtered = input.filter { it.isDigit() || it in "+ -()" }
                    phone = filtered
                    if (filtered.isBlank() || filtered.count { it.isDigit() } in 8..15) phoneError = false
                },
                label = "Nomor Telepon",
                placeholder = "08xx xxxx xxxx",
                isError = phoneError,
                keyboardType = KeyboardType.Phone,
                testTag = "form_phone_input"
            )

            if (phoneError) {
                Text(
                    text = "Nomor telepon tidak valid",
                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.sp),
                    color = MaterialTheme.colorScheme.error,
                    modifier = Modifier.padding(start = 18.dp, top = 4.dp)
                )
            }

            Spacer(modifier = Modifier.height(12.dp))

            // 4. Input: Alamat PT
            MockupOutlinedField(
                value = address,
                onValueChange = { address = it },
                label = "Alamat PT",
                placeholder = "Alamat lengkap perusahaan",
                testTag = "form_address_input"
            )

            Spacer(modifier = Modifier.height(12.dp))

            // 5. Input: Bidang Industri PT (Dropdown)
            Box(modifier = Modifier.fillMaxWidth()) {
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(54.dp)
                        .clickable { industryDropdownOpen = true },
                    shape = RoundedCornerShape(22.dp),
                    color = Color.Transparent,
                    border = BorderStroke(1.dp, Color.Black.copy(alpha = 0.5f))
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(horizontal = 18.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = industry.ifBlank { "Bidang Industri PT" },
                            style = MaterialTheme.typography.bodyMedium.copy(
                                fontSize = 13.5.sp,
                                color = MockupTextDark
                            )
                        )
                        Icon(
                            imageVector = Icons.Default.ArrowDropDown,
                            contentDescription = null,
                            tint = MockupTextDark
                        )
                    }
                }

                DropdownMenu(
                    expanded = industryDropdownOpen,
                    onDismissRequest = { industryDropdownOpen = false },
                    modifier = Modifier.fillMaxWidth(0.9f)
                ) {
                    SampleIndustries.forEach { ind ->
                        DropdownMenuItem(
                            text = { Text(ind) },
                            onClick = {
                                industry = ind
                                industryDropdownOpen = false
                            }
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            // 6. Input: Status Progres Komunikasi (Dropdown)
            Box(modifier = Modifier.fillMaxWidth()) {
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(54.dp)
                        .clickable { statusDropdownOpen = true },
                    shape = RoundedCornerShape(22.dp),
                    color = Color.Transparent,
                    border = BorderStroke(1.dp, Color.Black.copy(alpha = 0.5f))
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(horizontal = 18.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "${status.label} (${status.percentage}%)",
                            style = MaterialTheme.typography.bodyMedium.copy(
                                fontSize = 13.5.sp,
                                color = MockupTextDark
                            )
                        )
                        Icon(
                            imageVector = Icons.Default.ArrowDropDown,
                            contentDescription = null,
                            tint = MockupTextDark
                        )
                    }
                }

                DropdownMenu(
                    expanded = statusDropdownOpen,
                    onDismissRequest = { statusDropdownOpen = false },
                    modifier = Modifier.fillMaxWidth(0.9f)
                ) {
                    PipelineStage.entries.forEach { stageItem ->
                        DropdownMenuItem(
                            text = { Text("${stageItem.label} (${stageItem.percentage}%)") },
                            onClick = {
                                status = stageItem
                                statusDropdownOpen = false
                            }
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            // 7. Input: Link Website
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(54.dp),
                shape = RoundedCornerShape(22.dp),
                color = Color.Transparent,
                border = BorderStroke(1.dp, Color.Black.copy(alpha = 0.5f))
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 18.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedTextField(
                        value = website,
                        onValueChange = { website = it },
                        placeholder = {
                            Text(
                                "Link Website",
                                style = MaterialTheme.typography.bodyMedium.copy(
                                    fontSize = 13.5.sp,
                                    color = MockupTextDark
                                )
                            )
                        },
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = Color.Transparent,
                            unfocusedBorderColor = Color.Transparent,
                            focusedContainerColor = Color.Transparent,
                            unfocusedContainerColor = Color.Transparent
                        ),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    Icon(
                        imageVector = Icons.Default.Link,
                        contentDescription = null,
                        tint = MockupTextDark,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            // 8. Input: Catatan Penawaran
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(84.dp),
                shape = RoundedCornerShape(22.dp),
                color = Color.Transparent,
                border = BorderStroke(1.dp, Color.Black.copy(alpha = 0.5f))
            ) {
                OutlinedTextField(
                    value = notes,
                    onValueChange = { notes = it },
                    placeholder = {
                        Text(
                            "Catatan Penawaran",
                            style = MaterialTheme.typography.bodyMedium.copy(
                                fontSize = 13.5.sp,
                                color = MockupTextDark
                            )
                        )
                    },
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = Color.Transparent,
                        unfocusedBorderColor = Color.Transparent,
                        focusedContainerColor = Color.Transparent,
                        unfocusedContainerColor = Color.Transparent
                    ),
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 6.dp, vertical = 2.dp)
                )
            }

            Spacer(modifier = Modifier.height(24.dp))

            // Bottom Buttons: "Batal" (Grey pill) & "Simpan Perubahan" (Dark navy pill)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                // Batal Button
                Surface(
                    modifier = Modifier
                        .weight(0.8f)
                        .height(48.dp)
                        .clickable(onClick = onDismiss),
                    shape = RoundedCornerShape(24.dp),
                    color = Color(0xFFE2DFD8)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Text(
                            text = "Batal",
                            style = MaterialTheme.typography.titleSmall.copy(
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 14.sp
                            ),
                            color = MockupTextDark
                        )
                    }
                }

                // Simpan Perubahan Button
                Surface(
                    modifier = Modifier
                        .weight(1.2f)
                        .height(48.dp)
                        .clickable {
                            val emailValid = email.isBlank() || Patterns.EMAIL_ADDRESS.matcher(email.trim()).matches()
                            val phoneValid = phone.isBlank() || phone.count { it.isDigit() } in 8..15
                            nameError = name.isBlank()
                            emailError = !emailValid
                            phoneError = !phoneValid
                            if (!nameError && emailValid && phoneValid) {
                                val cType = if (isCustomer) CustomerType.CUSTOMER else CustomerType.CALON_CUSTOMER
                                onSave(
                                    company?.id ?: 0L,
                                    name,
                                    cType,
                                    picName,
                                    email,
                                    phone,
                                    address,
                                    industry,
                                    status,
                                    website,
                                    notes,
                                    dealValue
                                )
                            }
                        }
                        .testTag("form_submit_button"),
                    shape = RoundedCornerShape(24.dp),
                    color = Color.Black
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Text(
                            text = "Simpan Perubahan",
                            style = MaterialTheme.typography.titleSmall.copy(
                                fontWeight = FontWeight.Bold,
                                fontSize = 14.sp
                            ),
                            color = Color.White
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun MockupOutlinedField(
    value: String,
    onValueChange: (String) -> Unit,
    placeholder: String,
    label: String? = null,
    isError: Boolean = false,
    testTag: String = "",
    keyboardType: KeyboardType = KeyboardType.Text
) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .height(54.dp),
        shape = RoundedCornerShape(22.dp),
        color = Color.Transparent,
        border = BorderStroke(
            1.dp,
            if (isError) MaterialTheme.colorScheme.error else Color.Black.copy(alpha = 0.5f)
        )
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 18.dp),
            verticalArrangement = Arrangement.Center
        ) {
            if (label != null && value.isNotBlank()) {
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                    color = MockupTextSecondary
                )
            }
            BasicTextField(
                value = value,
                onValueChange = onValueChange,
                textStyle = MaterialTheme.typography.bodyMedium.copy(
                    fontSize = 13.5.sp,
                    color = MockupTextDark
                ),
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = keyboardType),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag(testTag),
                decorationBox = { innerTextField ->
                    if (value.isBlank()) {
                        Text(
                            text = if (label != null) "$label\n$placeholder" else placeholder,
                            style = MaterialTheme.typography.bodyMedium.copy(
                                fontSize = 13.5.sp,
                                color = MockupTextDark.copy(alpha = 0.85f)
                            )
                        )
                    }
                    innerTextField()
                }
            )
        }
    }
}
