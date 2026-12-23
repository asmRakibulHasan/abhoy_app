package com.example.abhoy.ui.profile

import android.graphics.Bitmap
import androidx.activity.compose.LocalActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.annotation.StringRes
import androidx.appcompat.app.AppCompatDelegate
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.core.os.ConfigurationCompat
import androidx.core.os.LocaleListCompat
import androidx.core.view.WindowCompat
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.abhoy.R
import com.example.abhoy.data.Address
import com.example.abhoy.data.Contact
import com.example.abhoy.data.Photo
import com.example.abhoy.data.bloodTypes
import com.example.abhoy.ui.theme.Green

private val contactLabels =
    listOf(R.string.contact_primary, R.string.contact_secondary, R.string.contact_tertiary)

private val documents = listOf(Photo.Nid to R.string.nid_passport, Photo.License to R.string.driving_license)

// Each language is written in its own script so people can find theirs.
private val languages = listOf("en" to "English", "bn" to "বাংলা")

@Composable
fun ProfileScreen(
    onOpenAbout: () -> Unit,
    showMessage: (String) -> Unit,
    viewModel: ProfileViewModel = viewModel()
) {
    LightStatusBarIcons()

    val message = viewModel.message?.let { stringResource(it) }
    LaunchedEffect(message) {
        if (message != null) {
            showMessage(message)
            viewModel.messageShown()
        }
    }

    // Remembers which photo is being picked if Android restarts the app meanwhile.
    var picking by rememberSaveable { mutableStateOf(Photo.Profile) }
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) viewModel.savePhoto(picking, uri)
    }
    val pick: (Photo) -> Unit = {
        picking = it
        picker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
    }

    viewModel.openDocument?.let { DocumentDialog(it, viewModel::closeDocument) }

    Column(
        verticalArrangement = Arrangement.spacedBy(16.dp),
        modifier = Modifier
            .fillMaxSize()
            .background(Green)
            .statusBarsPadding()
            .background(MaterialTheme.colorScheme.background)
            .imePadding()
            .verticalScroll(rememberScrollState())
    ) {
        ProfileHeader(viewModel.profilePhoto, onChangePhoto = { pick(Photo.Profile) })
        val profile = viewModel.profile ?: return@Column
        Column(
            verticalArrangement = Arrangement.spacedBy(16.dp),
            modifier = Modifier.padding(start = 16.dp, end = 16.dp, bottom = 16.dp)
        ) {
            ProfileField(R.string.full_name, profile.fullName, { viewModel.update { copy(fullName = it) } })

            Section(R.string.emergency_contacts) {
                profile.contacts.forEachIndexed { index, contact ->
                    ContactFields(contactLabels[index], contact, viewModel.showPhoneErrors) { viewModel.updateContact(index, it) }
                }
            }
            Section(R.string.present_address) {
                AddressFields(profile.presentAddress) { viewModel.update { copy(presentAddress = it) } }
            }
            Section(R.string.permanent_address) {
                AddressFields(profile.permanentAddress) { viewModel.update { copy(permanentAddress = it) } }
            }
            Section(R.string.medical_information) {
                Picker(R.string.blood_type, profile.bloodType, bloodTypes) { index ->
                    viewModel.update { copy(bloodType = bloodTypes[index]) }
                }
                ProfileField(
                    R.string.medical_history,
                    profile.medicalHistory,
                    { viewModel.update { copy(medicalHistory = it) } },
                    singleLine = false
                )
                ProfileField(
                    R.string.allergies,
                    profile.allergies,
                    { viewModel.update { copy(allergies = it) } },
                    singleLine = false
                )
            }
            Section(R.string.personal_documents) {
                documents.forEach { (photo, title) ->
                    DocumentRow(
                        title = title,
                        added = photo in viewModel.savedDocuments,
                        onPick = { pick(photo) },
                        onView = { viewModel.viewDocument(photo) },
                        onRemove = { viewModel.removePhoto(photo) }
                    )
                }
            }
            Section(R.string.settings) {
                LanguagePicker()
                DarkModeSwitch(viewModel::setDarkMode)
            }
            Surface(
                onClick = onOpenAbout,
                shape = RoundedCornerShape(9.dp),
                color = MaterialTheme.colorScheme.surface,
                shadowElevation = 1.dp
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth().heightIn(min = 56.dp).padding(horizontal = 14.dp)
                ) {
                    Text(stringResource(R.string.about_app), Modifier.weight(1f))
                    Icon(painterResource(R.drawable.ic_chevron), contentDescription = null)
                }
            }
            Button(
                onClick = viewModel::save,
                shape = RoundedCornerShape(9.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.secondary,
                    contentColor = MaterialTheme.colorScheme.onSecondary
                ),
                modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
            ) {
                Text(stringResource(R.string.save_profile))
            }
        }
    }
}

/** The header is green in both themes, so the status bar icons must be white here. */
@Composable
private fun LightStatusBarIcons() {
    val window = LocalActivity.current?.window ?: return
    val view = LocalView.current
    val darkTheme = isSystemInDarkTheme()
    DisposableEffect(window, darkTheme) {
        val controller = WindowCompat.getInsetsController(window, view)
        controller.isAppearanceLightStatusBars = false
        onDispose { controller.isAppearanceLightStatusBars = !darkTheme }
    }
}

@Composable
private fun ProfileHeader(photo: Bitmap?, onChangePhoto: () -> Unit) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier.fillMaxWidth().background(Green).padding(16.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Icon(
                painterResource(R.drawable.ic_logo),
                contentDescription = null,
                tint = Color.Unspecified,
                modifier = Modifier.size(26.dp)
            )
            Text(
                stringResource(R.string.app_name),
                color = Color.White,
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.SemiBold
            )
        }
        Box {
            Surface(shape = CircleShape, color = MaterialTheme.colorScheme.secondaryContainer) {
                if (photo != null) {
                    Image(
                        photo.asImageBitmap(),
                        contentDescription = null,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.size(96.dp)
                    )
                } else {
                    Icon(
                        painterResource(R.drawable.ic_profile),
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSecondaryContainer,
                        modifier = Modifier.padding(18.dp).size(60.dp)
                    )
                }
            }
            Surface(
                onClick = onChangePhoto,
                shape = CircleShape,
                color = MaterialTheme.colorScheme.surface,
                shadowElevation = 2.dp,
                modifier = Modifier.align(Alignment.BottomEnd).size(36.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        painterResource(R.drawable.ic_camera),
                        stringResource(R.string.change_photo),
                        Modifier.size(18.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun Section(@StringRes title: Int, content: @Composable ColumnScope.() -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(
            stringResource(title),
            style = MaterialTheme.typography.titleSmall,
            modifier = Modifier.padding(start = 4.dp).semantics { heading() }
        )
        Surface(shape = RoundedCornerShape(9.dp), color = MaterialTheme.colorScheme.surface) {
            Column(
                verticalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth().padding(12.dp),
                content = content
            )
        }
    }
}

@Composable
private fun ProfileField(
    @StringRes label: Int,
    value: String,
    onChange: (String) -> Unit,
    modifier: Modifier = Modifier,
    singleLine: Boolean = true,
    keyboardType: KeyboardType = KeyboardType.Text,
    @StringRes error: Int? = null
) {
    OutlinedTextField(
        value = value,
        onValueChange = onChange,
        label = { Text(stringResource(label), maxLines = 1) },
        singleLine = singleLine,
        isError = error != null,
        supportingText = error?.let { { Text(stringResource(it)) } },
        keyboardOptions = KeyboardOptions(keyboardType = keyboardType),
        modifier = modifier.fillMaxWidth()
    )
}

@Composable
private fun ContactFields(
    @StringRes title: Int,
    contact: Contact,
    showError: Boolean,
    onChange: (Contact) -> Unit
) {
    Text(stringResource(title), style = MaterialTheme.typography.labelLarge)
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        ProfileField(R.string.contact_name, contact.name, { onChange(contact.copy(name = it)) }, Modifier.weight(1f))
        ProfileField(
            R.string.contact_phone,
            contact.phone,
            { onChange(contact.copy(phone = it)) },
            Modifier.weight(1f),
            keyboardType = KeyboardType.Phone,
            error = if (showError && contact.hasPhoneError) R.string.invalid_phone else null
        )
    }
}

@Composable
private fun AddressFields(address: Address, onChange: (Address) -> Unit) {
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        ProfileField(R.string.division, address.division, { onChange(address.copy(division = it)) }, Modifier.weight(1f))
        ProfileField(R.string.district, address.district, { onChange(address.copy(district = it)) }, Modifier.weight(1f))
    }
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        ProfileField(R.string.upazila, address.upazila, { onChange(address.copy(upazila = it)) }, Modifier.weight(1f))
        ProfileField(R.string.union, address.union, { onChange(address.copy(union = it)) }, Modifier.weight(1f))
    }
    ProfileField(R.string.village, address.village, { onChange(address.copy(village = it)) })
}

@Composable
private fun Picker(@StringRes label: Int, value: String, options: List<String>, onPick: (Int) -> Unit) {
    var open by remember { mutableStateOf(false) }
    Box {
        OutlinedButton(
            onClick = { open = true },
            shape = RoundedCornerShape(4.dp),
            contentPadding = PaddingValues(horizontal = 16.dp),
            colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.onSurface),
            modifier = Modifier.fillMaxWidth().heightIn(min = 56.dp)
        ) {
            Text(stringResource(label), Modifier.weight(1f), color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text(value)
            Icon(painterResource(R.drawable.ic_expand), contentDescription = null, Modifier.padding(start = 8.dp).size(18.dp))
        }
        DropdownMenu(expanded = open, onDismissRequest = { open = false }) {
            options.forEachIndexed { index, option ->
                DropdownMenuItem(
                    text = { Text(option) },
                    onClick = {
                        open = false
                        onPick(index)
                    }
                )
            }
        }
    }
}

@Composable
private fun DocumentRow(
    @StringRes title: Int,
    added: Boolean,
    onPick: () -> Unit,
    onView: () -> Unit,
    onRemove: () -> Unit
) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        Icon(
            painterResource(R.drawable.ic_id_card),
            contentDescription = null,
            tint = MaterialTheme.colorScheme.secondary
        )
        Column(Modifier.weight(1f)) {
            Text(stringResource(title), style = MaterialTheme.typography.titleSmall)
            Text(
                stringResource(if (added) R.string.photo_added else R.string.not_added),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        if (added) {
            TextButton(onClick = onRemove) { Text(stringResource(R.string.remove)) }
        }
    }
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Button(
            onClick = onPick,
            colors = ButtonDefaults.buttonColors(
                containerColor = MaterialTheme.colorScheme.secondary,
                contentColor = MaterialTheme.colorScheme.onSecondary
            ),
            modifier = Modifier.weight(1f).heightIn(min = 48.dp)
        ) { Text(stringResource(if (added) R.string.change else R.string.add_photo)) }
        OutlinedButton(onClick = onView, enabled = added, modifier = Modifier.weight(1f).heightIn(min = 48.dp)) {
            Text(stringResource(R.string.view))
        }
    }
}

@Composable
private fun LanguagePicker() {
    val current = ConfigurationCompat.getLocales(LocalConfiguration.current)[0]?.language
    val selected = languages.firstOrNull { it.first == current } ?: languages.first()
    Picker(R.string.app_language, selected.second, languages.map { it.second }) { index ->
        AppCompatDelegate.setApplicationLocales(LocaleListCompat.forLanguageTags(languages[index].first))
    }
}

@Composable
private fun DarkModeSwitch(onChange: (Boolean) -> Unit) {
    val dark = isSystemInDarkTheme()
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp)
            .toggleable(value = dark, role = Role.Switch, onValueChange = onChange)
            .padding(horizontal = 4.dp)
    ) {
        Text(stringResource(R.string.dark_mode), Modifier.weight(1f))
        Switch(checked = dark, onCheckedChange = null)
    }
}

@Composable
private fun DocumentDialog(document: Bitmap, onClose: () -> Unit) {
    AlertDialog(
        onDismissRequest = onClose,
        confirmButton = { TextButton(onClick = onClose) { Text(stringResource(R.string.close)) } },
        text = {
            Image(
                document.asImageBitmap(),
                contentDescription = stringResource(R.string.personal_documents),
                modifier = Modifier.fillMaxWidth()
            )
        }
    )
}
