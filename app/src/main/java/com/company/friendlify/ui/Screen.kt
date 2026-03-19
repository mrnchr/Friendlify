@file:OptIn(ExperimentalMaterial3Api::class)

package com.company.friendlify.ui

import android.app.*
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.*
import androidx.compose.foundation.shape.*
import androidx.compose.foundation.text.*
import androidx.compose.material.icons.*
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.*
import androidx.compose.ui.draw.*
import androidx.compose.ui.focus.*
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.vector.*
import androidx.compose.ui.platform.*
import androidx.compose.ui.res.*
import androidx.compose.ui.text.input.*
import androidx.compose.ui.tooling.preview.*
import androidx.compose.ui.unit.*
import com.company.friendlify.*
import com.company.friendlify.R
import com.company.friendlify.database.*
import com.company.friendlify.ui.components.*
import com.company.friendlify.ui.theme.*
import java.time.*
import java.time.format.*
import java.util.*

sealed class Screen {
    object Contacts : Screen()
    object Meetings : Screen()
}

@Preview(showSystemUi = true)
@Composable
@ExperimentalMaterial3Api
fun PreviewUI() {
    val canvas = Singleton.FriendlifyCanvas
    canvas.DrawCanvas()
}

object Singleton {
    val FriendlifyCanvas: FriendlifyCanvas = FriendlifyCanvas()
}

@OptIn(ExperimentalMaterial3Api::class)
class FriendlifyCanvas(val viewModel: MainViewModel? = null) {
    private enum class ContactsSortType(val labelResId: Int) {
        ALPHABET(R.string.contacts_sort_alphabet),
        CLOSENESS(R.string.contacts_sort_closeness),
        ENERGY(R.string.contacts_sort_energy),
        USEFULNESS(R.string.contacts_sort_usefulness),
        FREQUENCY(R.string.contacts_sort_frequency),
    }

    private var addContact by mutableStateOf(false)
    private var addMeeting by mutableStateOf(false)
    private var editContact by mutableStateOf(
        ContactUI(
            ContactEntity(
                id = -1,
                name = "",
                goalId = CommunicationGoal.DEVELOP.id,
                frequencyNum = 1,
                frequencySize = 1,
                frequencyType = FrequencyType.MONTH.id,
                nextMeetingNote = "",
                info = ""
            )
        )
    )
    private var isEditContactVisible by mutableStateOf(false)
    private var editMeeting by mutableStateOf(
        MeetingEntity(
            title = "",
            dateTimeEpochMillis = System.currentTimeMillis(),
            note = ""
        )
    )
    private var isEditMeetingVisible by mutableStateOf(false)

    @Composable
    @OptIn(ExperimentalMaterial3Api::class)
    fun DrawCanvas() {
        var currentScreen by remember { mutableStateOf<Screen>(Screen.Contacts) }

        Scaffold(containerColor = MaterialTheme.colorScheme.background, bottomBar = {
            NavigationBar(
                modifier = Modifier.clip(RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp)),
                tonalElevation = 6.dp
            ) {
                NavigationBarItem(
                    selected = currentScreen == Screen.Contacts,
                    onClick = { currentScreen = Screen.Contacts },
                    icon = { Icon(Icons.Default.Person, null) },
                    label = { Text(stringResource(R.string.contacts)) },
                    colors = NavigationBarItemDefaults.colors(
                        selectedIconColor = MaterialTheme.colorScheme.primary,
                        selectedTextColor = MaterialTheme.colorScheme.primary
                    )
                )
                NavigationBarItem(
                    selected = currentScreen == Screen.Meetings,
                    onClick = { currentScreen = Screen.Meetings },
                    icon = { Icon(Icons.Default.Phone, null) },
                    label = { Text(stringResource(R.string.meetings)) },
                    colors = NavigationBarItemDefaults.colors(
                        selectedIconColor = MaterialTheme.colorScheme.primary,
                        selectedTextColor = MaterialTheme.colorScheme.primary
                    )
                )
            }
        }
        ) { paddingValues ->
            Box(
                modifier = Modifier
                    .padding(paddingValues)
                    .fillMaxSize()
            ) {
                when (currentScreen) {
                    Screen.Contacts -> ContactsScreen(
                        onAdd = {
                            addContact = true
                        },
                        onEdit = { contact ->
                            editContact = contact
                            isEditContactVisible = true
                        }
                    )

                    Screen.Meetings -> MeetingsScreen(
                        onAdd = {
                            addMeeting = true
                        },
                        onEdit = { meeting ->
                            editMeeting = meeting
                            isEditMeetingVisible = true
                        }
                    )
                }
            }
        }

        if (addContact) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.5f))
                    .clickable { }
            )

            NewContactScreen(
                onClose = {
                    addContact = false
                },
                onSave = { contact ->
                    viewModel?.addContact(contact)
                    addContact = false
                })
        }

        if (isEditContactVisible) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.5f))
                    .clickable { }
            )

            EditContactScreen(
                contact = editContact,
                onClose = {
                    isEditContactVisible = false
                },
                onDelete = { contact ->
                    viewModel?.deleteContact(contact)
                    isEditContactVisible = false
                },
                onSave = { contact ->
                    viewModel?.updateContact(contact)
                    isEditContactVisible = false
                }
            )
        }

        if (addMeeting) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.5f))
                    .clickable { }
            )

            NewMeetingScreen(
                contacts = viewModel?.contactsUI?.collectAsState(initial = emptyList())?.value
                    ?: emptyList(),
                onClose = {
                    addMeeting = false
                },
                onSave = { meeting, participants ->
                    viewModel?.saveMeeting(meeting, participants)
                    addMeeting = false
                }
            )
        }

        if (isEditMeetingVisible) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.5f))
                    .clickable { }
            )
            val participants = viewModel?.meetingParticipants
                ?.collectAsState(initial = emptyList())
                ?.value
                ?.filter { it.meetingId == editMeeting.id }
                ?: emptyList()

            EditMeetingScreen(
                meeting = editMeeting,
                contacts = viewModel?.contactsUI?.collectAsState(initial = emptyList())?.value
                    ?: emptyList(),
                initialParticipants = participants,
                onClose = {
                    isEditMeetingVisible = false
                },
                onDelete = { meeting ->
                    viewModel?.deleteMeeting(meeting)
                    isEditMeetingVisible = false
                },
                onSave = { meeting, meetingParticipants ->
                    viewModel?.saveMeeting(meeting, meetingParticipants)
                    isEditMeetingVisible = false
                }
            )
        }
    }

    @Composable
    @ExperimentalMaterial3Api
    fun ContactsScreen(
        onAdd: () -> Unit,
        onEdit: (ContactUI) -> Unit
    ) {
        val contacts by viewModel?.contactsUI?.collectAsState()
            ?: remember {
                mutableStateOf(
                    listOf(
                        ContactUI(
                            ContactEntity(
                                name = "A",
                                goalId = 2,
                            )
                        ),
                        ContactUI(
                            ContactEntity(
                                name = "B",
                                goalId = 1,
                            )
                        ),
                        ContactUI(
                            ContactEntity(
                                name = "C",
                                goalId = 3,
                            )
                        )
                    )
                )
            }
        var contactsSortType by remember { mutableStateOf(ContactsSortType.ALPHABET) }
        var sortAscending by remember { mutableStateOf(true) }
        var selectedGoalIds by remember { mutableStateOf(setOf<Int>()) }
        var sortMenuExpanded by remember { mutableStateOf(false) }
        val displayedContacts =
            remember(contacts, contactsSortType, sortAscending, selectedGoalIds) {
                val filtered = contacts.filter { contact ->
                    selectedGoalIds.isEmpty() || selectedGoalIds.contains(contact.goalId)
                }
                val sorted = when (contactsSortType) {
                    ContactsSortType.ALPHABET -> filtered.sortedBy { it.name.lowercase() }
                    ContactsSortType.CLOSENESS -> filtered.sortedBy { it.closenessLevel }
                    ContactsSortType.ENERGY -> filtered.sortedBy { it.energyLevel }
                    ContactsSortType.USEFULNESS -> filtered.sortedBy { it.usefulnessLevel }
                    ContactsSortType.FREQUENCY -> filtered.sortedBy { contact ->
                        val frequencyNum = if (contact.frequencyNum > 0) contact.frequencyNum else 1
                        val frequencySize =
                            if (contact.frequencySize > 0) contact.frequencySize else 1
                        val daysInPeriod = when (contact.frequencyType) {
                            FrequencyType.WEEK.id -> 7.0
                            FrequencyType.MONTH.id -> 30.0
                            else -> 30.0
                        }
                        frequencyNum.toDouble() / (frequencySize * daysInPeriod)
                    }
                }
                if (sortAscending) sorted else sorted.reversed()
            }
        val isFiltered = selectedGoalIds.isNotEmpty()

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 16.dp, vertical = 12.dp),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 4.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = stringResource(R.string.contacts),
                        style = MaterialTheme.typography.headlineSmall,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    Text(
                        text = stringResource(R.string.contacts_subtitle, displayedContacts.size),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                FilledTonalIconButton(
                    onClick = onAdd,
                    modifier = Modifier.size(48.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Add,
                        contentDescription = stringResource(R.string.add_contact),
                        tint = GreenAction
                    )
                }
            }

            Spacer(modifier = Modifier.height(6.dp))
            HorizontalDivider(thickness = 1.dp)
            Spacer(modifier = Modifier.height(6.dp))

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 4.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                ExposedDropdownMenuBox(
                    expanded = sortMenuExpanded,
                    onExpandedChange = { sortMenuExpanded = it },
                    modifier = Modifier.weight(1f)
                ) {
                    OutlinedTextField(
                        value = stringResource(contactsSortType.labelResId),
                        onValueChange = {},
                        readOnly = true,
                        label = { Text(stringResource(R.string.contacts_sort_label)) },
                        trailingIcon = {
                            ExposedDropdownMenuDefaults.TrailingIcon(expanded = sortMenuExpanded)
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .menuAnchor(MenuAnchorType.PrimaryNotEditable),
                        singleLine = true
                    )
                    ExposedDropdownMenu(
                        expanded = sortMenuExpanded,
                        onDismissRequest = { sortMenuExpanded = false }
                    ) {
                        ContactsSortType.entries.forEach { type ->
                            DropdownMenuItem(
                                text = { Text(stringResource(type.labelResId)) },
                                onClick = {
                                    contactsSortType = type
                                    sortMenuExpanded = false
                                }
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.width(12.dp))

                OutlinedButton(
                    onClick = { sortAscending = !sortAscending },
                    contentPadding = PaddingValues(
                        start = 12.dp,
                        top = 8.dp,
                        end = 12.dp,
                        bottom = 8.dp
                    ),
                    modifier = Modifier.weight(0.5f)
                ) {
                    Text(
                        if (sortAscending) {
                            stringResource(R.string.sort_ascending)
                        } else {
                            stringResource(R.string.sort_descending)
                        }
                    )
                    Icon(
                        imageVector = if (sortAscending) Icons.Default.KeyboardArrowUp else Icons.Default.KeyboardArrowDown,
                        contentDescription = null
                    )
                }
            }

            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                contentPadding = PaddingValues(horizontal = 4.dp)
            ) {
                item {
                    FilterChip(
                        selected = selectedGoalIds.isEmpty(),
                        onClick = { selectedGoalIds = emptySet() },
                        label = { Text(stringResource(R.string.filter_all_goals)) }
                    )
                }
                items(CommunicationGoal.entries) { goal ->
                    val selected = selectedGoalIds.contains(goal.id)
                    FilterChip(
                        selected = selected,
                        onClick = {
                            selectedGoalIds = if (selected) {
                                selectedGoalIds - goal.id
                            } else {
                                selectedGoalIds + goal.id
                            }
                        },
                        label = { Text(stringResource(goal.stringId)) }
                    )
                }
            }

            Spacer(modifier = Modifier.height(6.dp))
            HorizontalDivider(thickness = 1.dp)
            Spacer(modifier = Modifier.height(6.dp))

            if (displayedContacts.isEmpty()) {
                EmptyState(
                    icon = Icons.Default.Person,
                    title = if (isFiltered) {
                        stringResource(R.string.empty_filtered_contacts_title)
                    } else {
                        stringResource(R.string.empty_contacts_title)
                    },
                    subtitle = if (isFiltered) {
                        stringResource(R.string.empty_filtered_contacts_subtitle)
                    } else {
                        stringResource(R.string.empty_contacts_subtitle)
                    },
                    modifier = Modifier.weight(1f)
                )
            } else {
                LazyColumn(
                    contentPadding = PaddingValues(bottom = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    items(displayedContacts, { it.id }) { contact ->
                        ContactListItem(
                            item = contact,
                            onClick = { onEdit(contact) }
                        )
                    }
                }
            }
        }
    }

    @OptIn(ExperimentalMaterial3Api::class)
    @Composable
    fun NewContactScreen(
        onClose: () -> Unit,
        onSave: (ContactEntity) -> Unit
    ) {
        ContactFormContent(
            title = null,
            initialContact = ContactUI(
                ContactEntity(
                    name = "",
                    goalId = CommunicationGoal.DEVELOP.id,
                    frequencyNum = 1,
                    frequencySize = 1,
                    frequencyType = FrequencyType.MONTH.id,
                    nextMeetingNote = "",
                    info = ""
                )
            ),
            showDeleteButton = false, onClose = onClose, onDelete = {}, onSave = onSave
        )
    }

    @OptIn(ExperimentalMaterial3Api::class)
    @Composable
    fun EditContactScreen(
        contact: ContactUI,
        onClose: () -> Unit,
        onDelete: (ContactEntity) -> Unit,
        onSave: (ContactEntity) -> Unit
    ) {
        ContactFormContent(
            title = null,
            initialContact = contact,
            showDeleteButton = true,
            onClose = onClose,
            onDelete = onDelete,
            onSave = onSave
        )
    }

    @OptIn(ExperimentalMaterial3Api::class)
    @Composable
    private fun ContactFormContent(
        title: String?,
        initialContact: ContactUI,
        showDeleteButton: Boolean,
        onClose: () -> Unit,
        onDelete: (ContactEntity) -> Unit,
        onSave: (ContactEntity) -> Unit
    ) {
        var contactName by remember(initialContact.id) { mutableStateOf(initialContact.name) }
        var communicationGoal by remember(initialContact.id) { mutableStateOf(CommunicationGoal.entries.first { it.id == initialContact.goalId }) }
        var frequencyNum by remember(initialContact.id) { mutableStateOf(initialContact.frequencyNum.toString()) }
        var frequencySize by remember(initialContact.id) { mutableStateOf(initialContact.frequencySize.toString()) }
        var frequencyType by remember(initialContact.id) { mutableStateOf(FrequencyType.entries.first { it.id == initialContact.frequencyType }) }
        var closenessLevel by remember(initialContact.id) { mutableStateOf(initialContact.closenessLevel) }
        var energyLevel by remember(initialContact.id) { mutableStateOf(initialContact.energyLevel) }
        var usefulnessLevel by remember(initialContact.id) { mutableStateOf(initialContact.usefulnessLevel) }
        var nextMeetingNote by remember(initialContact.id) { mutableStateOf(initialContact.nextMeetingNote) }
        var shortInfo by remember(initialContact.id) { mutableStateOf(initialContact.info) }
        var goalDropdownExpanded by remember(initialContact.id) { mutableStateOf(false) }
        var frequencyTypeDropdownExpanded by remember(initialContact.id) { mutableStateOf(false) }
        val isFormValid = contactName.isNotBlank()
        var isFrequencyNumFocused by remember { mutableStateOf(false) }
        var isFrequencySizeFocused by remember { mutableStateOf(false) }

        Surface(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 12.dp, vertical = 36.dp),
            shape = RoundedCornerShape(28.dp),
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 2.dp
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 16.dp, vertical = 14.dp)
            ) {
                title?.let {
                    Text(
                        text = it,
                        style = MaterialTheme.typography.headlineSmall
                    )
                }
                Spacer(modifier = Modifier.height(10.dp))
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    FormSection(title = stringResource(R.string.main_information_title)) {
                        OutlinedTextField(
                            value = contactName,
                            onValueChange = { contactName = it },
                            label = { Text(stringResource(R.string.contact_name_placeholder)) },
                            modifier = Modifier.fillMaxWidth(),
                            singleLine = true
                        )
                    }

                    FormSection(title = stringResource(R.string.communication_settings_title)) {
                        DropdownField(
                            label = stringResource(R.string.connection_goal_title),
                            valueText = stringResource(communicationGoal.stringId),
                            expanded = goalDropdownExpanded,
                            onExpandedChange = { goalDropdownExpanded = it },
                            options = CommunicationGoal.entries,
                            optionText = { stringResource(it.stringId) },
                            onSelect = { communicationGoal = it }
                        )

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            OutlinedTextField(
                                value = frequencyNum,
                                onValueChange = { input ->
                                    val sanitized = input.filter { it.isDigit() }.take(2)
                                    frequencyNum = sanitized
                                },
                                modifier = Modifier
                                    .width(80.dp)
                                    .onFocusChanged { focusState ->
                                        val wasFocused = isFrequencyNumFocused
                                        isFrequencyNumFocused = focusState.isFocused

                                        if (wasFocused && !focusState.isFocused) {
                                            frequencyNum = frequencyNum
                                                .trimStart('0')
                                                .ifEmpty { "1" }
                                        }
                                    },
                                label = { Text(stringResource(R.string.frequency_times_label)) },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                singleLine = true
                            )

                            val frequencyNumValue = frequencyNum.toIntOrNull()?.takeIf { it > 0 } ?: 1

                            Text(
                                text = pluralStringResource(
                                    R.plurals.times_in,
                                    frequencyNumValue
                                ),
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )

                            OutlinedTextField(
                                value = frequencySize,
                                onValueChange = { input ->
                                    val sanitized = input.filter { it.isDigit() }.take(2)
                                    frequencySize = sanitized
                                },
                                modifier = Modifier
                                    .width(80.dp)
                                    .onFocusChanged { focusState ->
                                        val wasFocused = isFrequencySizeFocused
                                        isFrequencySizeFocused = focusState.isFocused

                                        if (wasFocused && !focusState.isFocused) {
                                            frequencySize = frequencySize
                                                .trimStart('0')
                                                .ifEmpty { "1" }
                                        }
                                    },
                                label = { Text(stringResource(R.string.frequency_period_label)) },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                singleLine = true
                            )
                        }

                        val frequencySizeValue = frequencySize.toIntOrNull()?.takeIf { it > 0 } ?: 1

                        DropdownField(
                            label = stringResource(R.string.frequency_unit_title),
                            valueText = pluralStringResource(
                                frequencyType.pluralStringId,
                                frequencySizeValue
                            ),
                            expanded = frequencyTypeDropdownExpanded,
                            onExpandedChange = { frequencyTypeDropdownExpanded = it },
                            options = FrequencyType.entries,
                            optionText = {
                                pluralStringResource(
                                    it.pluralStringId,
                                    frequencySizeValue
                                )
                            },
                            onSelect = { frequencyType = it }
                        )
                    }

                    if (!addContact) {
                        FormSection(title = stringResource(R.string.relationship_levels_title)) {
                            DropdownField(
                                label = stringResource(R.string.closeness_level_title),
                                valueText = stringResource(closenessLevel.stringId),
                                expanded = false,
                                onExpandedChange = { },
                                options = emptyList<ClosenessLevel>(),
                                optionText = { "" },
                                onSelect = { },
                                hasArrow = false
                            )

                            DropdownField(
                                label = stringResource(R.string.energy_level_title),
                                valueText = stringResource(energyLevel.stringId),
                                expanded = false,
                                onExpandedChange = { },
                                options = emptyList<ClosenessLevel>(),
                                optionText = { "" },
                                onSelect = { },
                                hasArrow = false
                            )

                            DropdownField(
                                label = stringResource(R.string.usefulness_level_title),
                                valueText = stringResource(usefulnessLevel.stringId),
                                expanded = false,
                                onExpandedChange = { },
                                options = emptyList<ClosenessLevel>(),
                                optionText = { "" },
                                onSelect = { },
                                hasArrow = false
                            )
                        }
                    }
                    val detailsTitleId =
                        if (addContact) R.string.details_section_title else R.string.notes_section_title

                    FormSection(title = stringResource(detailsTitleId)) {
                        if (!addContact) {
                            OutlinedTextField(
                                value = nextMeetingNote,
                                onValueChange = { nextMeetingNote = it },
                                label = { Text(stringResource(R.string.next_meeting_note_title)) },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(110.dp),
                                maxLines = 4
                            )
                        }

                        OutlinedTextField(
                            value = shortInfo,
                            onValueChange = { shortInfo = it },
                            label = { Text(stringResource(R.string.short_info_placeholder)) },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(130.dp),
                            maxLines = 5
                        )
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    if (showDeleteButton) {
                        OutlinedButton(
                            onClick = {
                                onDelete(initialContact.entity)
                            },
                            modifier = Modifier.weight(1f),
                            colors = ButtonDefaults.outlinedButtonColors(
                                contentColor = MaterialTheme.colorScheme.error
                            )
                        ) {
                            Text(stringResource(R.string.delete_contact))
                        }
                    }
                    OutlinedButton(
                        onClick = onClose,
                        modifier = Modifier.weight(1f)
                    ) {
                        Text(stringResource(R.string.cancel))
                    }
                    Button(
                        onClick = {
                            onSave(
                                ContactEntity(
                                    id = initialContact.id,
                                    name = contactName.trim(),
                                    goalId = communicationGoal.id,
                                    frequencyNum = frequencyNum.toInt(),
                                    frequencySize = frequencySize.toInt(),
                                    frequencyType = frequencyType.id,
                                    nextMeetingNote = nextMeetingNote,
                                    info = shortInfo,
                                )
                            )
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = GreenAction),
                        modifier = Modifier.weight(1f),
                        enabled = isFormValid
                    ) {
                        Text(stringResource(R.string.save_contact))
                    }
                }
            }
        }
    }

    @Composable
    private fun FormSection(
        title: String,
        content: @Composable ColumnScope.() -> Unit
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.primary,
            modifier = Modifier.padding(horizontal = 6.dp)
        )
        Surface(
            shape = RoundedCornerShape(20.dp),
            tonalElevation = 1.dp,
            color = MaterialTheme.colorScheme.surfaceContainerLow
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
                content = content
            )
        }
    }

    @OptIn(ExperimentalMaterial3Api::class)
    @Composable
    private fun <T> DropdownField(
        label: String,
        valueText: String,
        expanded: Boolean,
        onExpandedChange: (Boolean) -> Unit,
        options: List<T>,
        optionText: @Composable (T) -> String,
        onSelect: (T) -> Unit,
        hasArrow: Boolean = true
    ) {
        ExposedDropdownMenuBox(
            expanded = expanded,
            onExpandedChange = onExpandedChange
        ) {
            OutlinedTextField(
                value = valueText,
                onValueChange = {},
                readOnly = true,
                label = { Text(label) },
                trailingIcon = { if (hasArrow) ExposedDropdownMenuDefaults.TrailingIcon(expanded = expanded) },
                modifier = Modifier
                    .fillMaxWidth()
                    .menuAnchor(MenuAnchorType.PrimaryNotEditable)
            )

            ExposedDropdownMenu(
                expanded = expanded,
                onDismissRequest = { onExpandedChange(false) }
            ) {
                options.forEach { option ->
                    DropdownMenuItem(
                        text = { Text(optionText(option)) },
                        onClick = {
                            onSelect(option)
                            onExpandedChange(false)
                        }
                    )
                }
            }
        }
    }

    @Composable
    fun MeetingsScreen(
        onAdd: () -> Unit,
        onEdit: (MeetingEntity) -> Unit
    ) {
        val meetings by viewModel?.meetings?.collectAsState(initial = emptyList())
            ?: remember { mutableStateOf(emptyList()) }
        val participants by viewModel?.meetingParticipants?.collectAsState(initial = emptyList())
            ?: remember { mutableStateOf(emptyList()) }
        val contacts by viewModel?.contactsUI?.collectAsState(initial = emptyList())
            ?: remember { mutableStateOf(emptyList()) }
        var sortAscending by remember { mutableStateOf(true) }
        var selectedContactIds by remember { mutableStateOf(setOf<Long>()) }
        val participantsCountByMeeting = remember(participants) {
            participants.groupBy { it.meetingId }.mapValues { it.value.size }
        }
        val participantIdsByMeeting = remember(participants) {
            participants
                .groupBy { it.meetingId }
                .mapValues { (_, value) -> value.map { it.contactId }.toSet() }
        }
        val displayedMeetings = remember(
            meetings,
            participantIdsByMeeting,
            selectedContactIds,
            sortAscending
        ) {
            val filteredMeetings = meetings.filter { meeting ->
                selectedContactIds.isEmpty() || selectedContactIds.any { contactId ->
                    participantIdsByMeeting[meeting.id]?.contains(contactId) == true
                }
            }

            if (sortAscending) {
                filteredMeetings.sortedBy { it.dateTimeEpochMillis }
            } else {
                filteredMeetings.sortedByDescending { it.dateTimeEpochMillis }
            }
        }
        val isFiltered = selectedContactIds.isNotEmpty()

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 16.dp, vertical = 12.dp)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 4.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = stringResource(R.string.meetings),
                        style = MaterialTheme.typography.headlineSmall,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    Text(
                        text = stringResource(R.string.meetings_subtitle),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                FilledTonalIconButton(
                    onClick = onAdd,
                    modifier = Modifier.size(48.dp)
                ) {
                    Icon(
                        Icons.Default.Add,
                        contentDescription = stringResource(R.string.add_meeting),
                        tint = GreenAction
                    )
                }
            }

            Spacer(modifier = Modifier.height(6.dp))
            HorizontalDivider(thickness = 1.dp)
            Spacer(modifier = Modifier.height(6.dp))

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 4.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = if (sortAscending) {
                        stringResource(R.string.sort_oldest_first)
                    } else {
                        stringResource(R.string.sort_newest_first)
                    },
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                OutlinedButton(
                    onClick = { sortAscending = !sortAscending },
                    contentPadding = PaddingValues(
                        start = 12.dp,
                        top = 8.dp,
                        end = 12.dp,
                        bottom = 8.dp
                    )
                ) {
                    Text(stringResource(R.string.sort_button_label))
                    Spacer(modifier = Modifier.width(4.dp))
                    Icon(
                        imageVector = if (sortAscending) Icons.Default.KeyboardArrowUp else Icons.Default.KeyboardArrowDown,
                        contentDescription = null
                    )
                }
            }

            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                contentPadding = PaddingValues(horizontal = 4.dp)
            ) {
                item {
                    FilterChip(
                        selected = selectedContactIds.isEmpty(),
                        onClick = { selectedContactIds = emptySet() },
                        label = { Text(stringResource(R.string.filter_all_contacts)) }
                    )
                }
                items(contacts) { contact ->
                    val selected = selectedContactIds.contains(contact.id)
                    FilterChip(
                        selected = selected,
                        onClick = {
                            selectedContactIds = if (selected) {
                                selectedContactIds - contact.id
                            } else {
                                selectedContactIds + contact.id
                            }
                        },
                        label = { Text(contact.name) }
                    )
                }
            }

            Spacer(modifier = Modifier.height(6.dp))
            HorizontalDivider(thickness = 1.dp)
            Spacer(modifier = Modifier.height(6.dp))

            if (displayedMeetings.isEmpty()) {
                EmptyState(
                    icon = Icons.Default.DateRange,
                    title = if (isFiltered) {
                        stringResource(R.string.empty_filtered_meetings_title)
                    } else {
                        stringResource(R.string.empty_meetings_title)
                    },
                    subtitle = if (isFiltered) {
                        stringResource(R.string.empty_filtered_meetings_subtitle)
                    } else {
                        stringResource(R.string.empty_meetings_subtitle)
                    },
                    modifier = Modifier.weight(1f)
                )
            } else {
                LazyColumn(
                    contentPadding = PaddingValues(bottom = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    items(displayedMeetings) { meeting ->
                        MeetingListItem(
                            meeting = meeting,
                            participantsCount = participantsCountByMeeting[meeting.id] ?: 0,
                            onClick = { onEdit(meeting) }
                        )
                    }
                }
            }
        }
    }

    data class MeetingParticipantDraft(
        val contactId: Long,
        val contactName: String,
        val selected: Boolean,
        val closenessDelta: ClosenessDelta,
        val interactionDurationMinutes: String,
        val energyLevel: ContactLevel,
        val usefulnessLevel: ContactLevel,
        val note: String
    )

    @Composable
    private fun MeetingListItem(
        meeting: MeetingEntity,
        participantsCount: Int,
        onClick: () -> Unit
    ) {
        val meetingDate = remember(meeting.dateTimeEpochMillis) {
            DateTimeFormatter.ofPattern("dd.MM.yyyy HH:mm")
                .withZone(ZoneId.systemDefault())
                .format(Instant.ofEpochMilli(meeting.dateTimeEpochMillis))
        }

        Card(
            modifier = Modifier
                .fillMaxWidth()
                .clickable(onClick = onClick),
            shape = MaterialTheme.shapes.medium,
            colors = CardDefaults.cardColors(
                containerColor = MaterialTheme.colorScheme.surface
            ),
            elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text(
                    text = meeting.title,
                    style = MaterialTheme.typography.titleMedium
                )
                Text(
                    text = meetingDate,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    text = stringResource(R.string.meeting_participants_count, participantsCount),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.primary
                )
                if (meeting.note.isNotBlank()) {
                    Text(
                        text = meeting.note,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }

    @Composable
    fun NewMeetingScreen(
        contacts: List<ContactUI>,
        onClose: () -> Unit,
        onSave: (MeetingEntity, List<MeetingParticipantEntity>) -> Unit
    ) {
        MeetingFormContent(
            title = null, // stringResource(R.string.new_meeting_title),
            initialMeeting = MeetingEntity(
                title = "",
                dateTimeEpochMillis = System.currentTimeMillis(),
                note = ""
            ),
            initialParticipants = emptyList(),
            contacts = contacts,
            showDeleteButton = false,
            onClose = onClose,
            onDelete = {},
            onSave = onSave
        )
    }

    @Composable
    fun EditMeetingScreen(
        meeting: MeetingEntity,
        contacts: List<ContactUI>,
        initialParticipants: List<MeetingParticipantEntity>,
        onClose: () -> Unit,
        onDelete: (MeetingEntity) -> Unit,
        onSave: (MeetingEntity, List<MeetingParticipantEntity>) -> Unit
    ) {
        MeetingFormContent(
            title = null, // stringResource(R.string.edit_meeting_title),
            initialMeeting = meeting,
            initialParticipants = initialParticipants,
            contacts = contacts,
            showDeleteButton = true,
            onClose = onClose,
            onDelete = onDelete,
            onSave = onSave
        )
    }

    @Composable
    private fun MeetingFormContent(
        title: String?,
        initialMeeting: MeetingEntity,
        initialParticipants: List<MeetingParticipantEntity>,
        contacts: List<ContactUI>,
        showDeleteButton: Boolean,
        onClose: () -> Unit,
        onDelete: (MeetingEntity) -> Unit,
        onSave: (MeetingEntity, List<MeetingParticipantEntity>) -> Unit
    ) {
        val context = LocalContext.current
        var meetingTitle by remember(initialMeeting.id) { mutableStateOf(initialMeeting.title) }
        var meetingDateMillis by remember(initialMeeting.id) { mutableStateOf(initialMeeting.dateTimeEpochMillis) }
        var meetingNote by remember(initialMeeting.id) { mutableStateOf(initialMeeting.note) }
        val dateText = remember(meetingDateMillis) {
            DateTimeFormatter.ofPattern("dd.MM.yyyy")
                .withZone(ZoneId.systemDefault())
                .format(Instant.ofEpochMilli(meetingDateMillis))
        }
        val timeText = remember(meetingDateMillis) {
            DateTimeFormatter.ofPattern("HH:mm")
                .withZone(ZoneId.systemDefault())
                .format(Instant.ofEpochMilli(meetingDateMillis))
        }
        val participantsDrafts = remember(initialMeeting.id, contacts, initialParticipants) {
            contacts.map { contact ->
                val existing = initialParticipants.find { it.contactId == contact.id }
                MeetingParticipantDraft(
                    contactId = contact.id,
                    contactName = contact.name,
                    selected = existing != null,
                    closenessDelta = ClosenessDelta.fromId(existing?.closenessDelta ?: 0),
                    interactionDurationMinutes = (existing?.interactionDurationMinutes
                        ?: 30).toString(),
                    energyLevel = ContactLevel.entries.first {
                        it.value == (existing?.energyLevelId ?: ContactLevel.MEDIUM.value)
                    },
                    usefulnessLevel = ContactLevel.entries.first {
                        it.value == (existing?.usefulnessLevelId ?: ContactLevel.MEDIUM.value)
                    },
                    note = existing?.note ?: ""
                )
            }
        }
        var participantDrafts by remember(initialMeeting.id, contacts, initialParticipants) {
            mutableStateOf(participantsDrafts)
        }
        val isFormValid = meetingTitle.isNotBlank()

        Surface(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 12.dp, vertical = 36.dp),
            shape = RoundedCornerShape(28.dp),
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 2.dp
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 16.dp, vertical = 14.dp)
            ) {
                title?.let {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.headlineSmall
                    )
                }

                Spacer(modifier = Modifier.height(10.dp))

                Column(
                    modifier = Modifier
                        .weight(1f)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    FormSection(title = stringResource(R.string.main_information_title)) {
                        OutlinedTextField(
                            value = meetingTitle,
                            onValueChange = { meetingTitle = it },
                            label = { Text(stringResource(R.string.meeting_title_label)) },
                            modifier = Modifier.fillMaxWidth(),
                            singleLine = true
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Box(modifier = Modifier.weight(1f)) {
                                OutlinedTextField(
                                    value = dateText,
                                    onValueChange = {},
                                    readOnly = true,
                                    label = { Text(stringResource(R.string.meeting_date_label)) },
                                    trailingIcon = { Icon(Icons.Default.DateRange, null) },
                                    modifier = Modifier.fillMaxWidth(),
                                    singleLine = true
                                )
                                Box(
                                    modifier = Modifier
                                        .matchParentSize()
                                        .clickable {
                                            val current = Calendar.getInstance().apply {
                                                timeInMillis = meetingDateMillis
                                            }
                                            DatePickerDialog(
                                                context,
                                                { _, year, month, dayOfMonth ->
                                                    val updated = Calendar.getInstance().apply {
                                                        timeInMillis = meetingDateMillis
                                                        set(Calendar.YEAR, year)
                                                        set(Calendar.MONTH, month)
                                                        set(Calendar.DAY_OF_MONTH, dayOfMonth)
                                                    }
                                                    meetingDateMillis = updated.timeInMillis
                                                },
                                                current.get(Calendar.YEAR),
                                                current.get(Calendar.MONTH),
                                                current.get(Calendar.DAY_OF_MONTH)
                                            ).show()
                                        }
                                )
                            }
                            Box(modifier = Modifier.weight(1f)) {
                                OutlinedTextField(
                                    value = timeText,
                                    onValueChange = {},
                                    readOnly = true,
                                    label = { Text(stringResource(R.string.meeting_time_label)) },
                                    trailingIcon = {
                                        Icon(
                                            ImageVector.vectorResource(R.drawable.outline_calendar_clock_24),
                                            null
                                        )
                                    },
                                    modifier = Modifier.fillMaxWidth(),
                                    singleLine = true
                                )
                                Box(
                                    modifier = Modifier
                                        .matchParentSize()
                                        .clickable {
                                            val current = Calendar.getInstance().apply {
                                                timeInMillis = meetingDateMillis
                                            }
                                            TimePickerDialog(
                                                context,
                                                { _, hourOfDay, minute ->
                                                    val updated = Calendar.getInstance().apply {
                                                        timeInMillis = meetingDateMillis
                                                        set(Calendar.HOUR_OF_DAY, hourOfDay)
                                                        set(Calendar.MINUTE, minute)
                                                        set(Calendar.SECOND, 0)
                                                        set(Calendar.MILLISECOND, 0)
                                                    }
                                                    meetingDateMillis = updated.timeInMillis
                                                },
                                                current.get(Calendar.HOUR_OF_DAY),
                                                current.get(Calendar.MINUTE),
                                                true
                                            ).show()
                                        }
                                )
                            }
                        }
                        OutlinedTextField(
                            value = meetingNote,
                            onValueChange = { meetingNote = it },
                            label = { Text(stringResource(R.string.meeting_note_label)) },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(120.dp),
                            maxLines = 4
                        )
                    }

                    FormSection(title = stringResource(R.string.meeting_participants_title)) {
                        participantDrafts.forEachIndexed { index, draft ->
                            Card(
                                shape = RoundedCornerShape(14.dp),
                                colors = CardDefaults.cardColors(
                                    containerColor = MaterialTheme.colorScheme.surface
                                )
                            ) {
                                var closenessDropdownExpanded by remember(initialMeeting.id) {
                                    mutableStateOf(
                                        false
                                    )
                                }

                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(12.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = draft.contactName,
                                            style = MaterialTheme.typography.titleSmall
                                        )
                                        Switch(
                                            checked = draft.selected,
                                            onCheckedChange = { checked ->
                                                participantDrafts =
                                                    participantDrafts.toMutableList().also {
                                                        it[index] = draft.copy(selected = checked)
                                                    }
                                            }
                                        )
                                    }

                                    if (draft.selected) {
                                        DropdownField(
                                            label = stringResource(R.string.closeness_delta_label),
                                            valueText = stringResource(draft.closenessDelta.stringId),
                                            expanded = closenessDropdownExpanded,
                                            onExpandedChange = {
                                                closenessDropdownExpanded = it
                                            },
                                            options = ClosenessDelta.entries,
                                            optionText = { stringResource(it.stringId) },
                                            onSelect = { selected ->
                                                participantDrafts =
                                                    participantDrafts.toMutableList().also {
                                                        it[index] =
                                                            draft.copy(closenessDelta = selected)
                                                    }
                                            }
                                        )
                                        var isFocused by remember { mutableStateOf(false) }

                                        OutlinedTextField(
                                            value = draft.interactionDurationMinutes,
                                            onValueChange = { value ->
                                                val sanitized =
                                                    value.filter { it.isDigit() }.take(3)
                                                participantDrafts =
                                                    participantDrafts.toMutableList().also {
                                                        it[index] = draft.copy(
                                                            interactionDurationMinutes = sanitized
                                                        )
                                                    }
                                            },
                                            label = { Text(stringResource(R.string.duration_minutes_label)) },
                                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                            modifier = Modifier
                                                .fillMaxSize()
                                                .onFocusChanged { focusState ->
                                                    val wasFocused = isFocused
                                                    isFocused = focusState.isFocused

                                                    if (wasFocused && !focusState.isFocused) {
                                                        val normalized =
                                                            draft.interactionDurationMinutes
                                                                .trimStart('0')
                                                                .ifEmpty { "30" }

                                                        participantDrafts =
                                                            participantDrafts.toMutableList().also {
                                                                it[index] = draft.copy(
                                                                    interactionDurationMinutes = normalized
                                                                )
                                                            }
                                                    }
                                                },
                                            singleLine = true
                                        )

                                        ParticipantLevelDropdown(
                                            label = stringResource(R.string.energy_level_title),
                                            selected = draft.energyLevel,
                                            onSelect = { selected ->
                                                participantDrafts =
                                                    participantDrafts.toMutableList()
                                                        .also {
                                                            it[index] =
                                                                draft.copy(energyLevel = selected)
                                                        }
                                            }
                                        )
                                        ParticipantLevelDropdown(
                                            label = stringResource(R.string.usefulness_level_title),
                                            selected = draft.usefulnessLevel,
                                            onSelect = { selected ->
                                                participantDrafts =
                                                    participantDrafts.toMutableList()
                                                        .also {
                                                            it[index] =
                                                                draft.copy(
                                                                    usefulnessLevel = selected
                                                                )
                                                        }
                                            }
                                        )
                                        OutlinedTextField(
                                            value = draft.note,
                                            onValueChange = { value ->
                                                participantDrafts =
                                                    participantDrafts.toMutableList()
                                                        .also {
                                                            it[index] =
                                                                draft.copy(note = value)
                                                        }
                                            },
                                            label = { Text(stringResource(R.string.participant_note_label)) },
                                            modifier = Modifier.fillMaxWidth(),
                                            maxLines = 2
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    if (showDeleteButton) {
                        OutlinedButton(
                            onClick = { onDelete(initialMeeting) },
                            modifier = Modifier.weight(1f),
                            colors = ButtonDefaults.outlinedButtonColors(
                                contentColor = MaterialTheme.colorScheme.error
                            )
                        ) {
                            Text(stringResource(R.string.delete_meeting))
                        }
                    }
                    OutlinedButton(
                        onClick = onClose,
                        modifier = Modifier.weight(1f)
                    ) {
                        Text(stringResource(R.string.cancel))
                    }
                    Button(
                        onClick = {
                            val selectedParticipants = participantDrafts
                                .filter { it.selected }
                                .map { draft ->
                                    MeetingParticipantEntity(
                                        meetingId = initialMeeting.id,
                                        contactId = draft.contactId,
                                        closenessDelta = draft.closenessDelta.value,
                                        interactionDurationMinutes = draft.interactionDurationMinutes.toInt(),
                                        energyLevelId = draft.energyLevel.value,
                                        usefulnessLevelId = draft.usefulnessLevel.value,
                                        note = draft.note
                                    )
                                }

                            onSave(
                                MeetingEntity(
                                    id = initialMeeting.id,
                                    title = meetingTitle.trim(),
                                    dateTimeEpochMillis = meetingDateMillis,
                                    note = meetingNote.trim()
                                ),
                                selectedParticipants
                            )
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = GreenAction),
                        modifier = Modifier.weight(1f),
                        enabled = isFormValid,
                    ) {
                        Text(stringResource(R.string.save_meeting))
                    }
                }
            }
        }
    }

    @OptIn(ExperimentalMaterial3Api::class)
    @Composable
    private fun ParticipantLevelDropdown(
        label: String,
        selected: ContactLevel,
        onSelect: (ContactLevel) -> Unit
    ) {
        var expanded by remember(selected) { mutableStateOf(false) }
        ExposedDropdownMenuBox(
            expanded = expanded,
            onExpandedChange = { expanded = it }
        ) {
            OutlinedTextField(
                value = stringResource(selected.stringId),
                onValueChange = {},
                readOnly = true,
                label = { Text(label) },
                trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = expanded) },
                modifier = Modifier
                    .fillMaxWidth()
                    .menuAnchor(MenuAnchorType.PrimaryNotEditable)
            )
            ExposedDropdownMenu(
                expanded = expanded,
                onDismissRequest = { expanded = false }
            ) {
                ContactLevel.entries.forEach { level ->
                    DropdownMenuItem(
                        text = { Text(stringResource(level.stringId)) },
                        onClick = {
                            onSelect(level)
                            expanded = false
                        }
                    )
                }
            }
        }
    }

    @Composable
    private fun EmptyState(
        icon: ImageVector,
        title: String,
        subtitle: String,
        modifier: Modifier = Modifier
    ) {
        Surface(
            modifier = modifier.fillMaxWidth(),
            shape = RoundedCornerShape(24.dp),
            tonalElevation = 2.dp,
            color = MaterialTheme.colorScheme.surfaceContainerLow
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 24.dp, vertical = 32.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(36.dp)
                )
                Spacer(modifier = Modifier.height(12.dp))
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}