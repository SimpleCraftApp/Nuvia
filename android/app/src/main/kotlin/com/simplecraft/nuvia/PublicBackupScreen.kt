package com.simplecraft.nuvia

import android.content.res.ColorStateList
import android.text.BidiFormatter
import android.text.InputFilter
import android.text.InputType
import android.text.format.Formatter
import android.view.Gravity
import android.view.View
import android.widget.ArrayAdapter
import android.widget.CheckBox
import android.widget.CheckedTextView
import android.widget.EditText
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.ListView
import android.widget.ProgressBar
import android.widget.TextView
import androidx.core.view.ViewCompat
import java.text.DateFormat
import java.util.Date

internal class PublicBackupScreen(private val host: PublicBackupActivity) {
    val style = VaultStyle(host)
    var back: () -> Unit = host::finish
        private set
    private var fields = emptyList<EditText>()
    private var recoveryKey: CharArray? = null
    private var keyView: TextView? = null
    private var progress: Progress? = null
    private data class Progress(val stage: TextView, val detail: TextView, val bar: ProgressBar)

    private fun string(resource: Int, vararg args: Any): String =
        if (args.isEmpty()) host.getString(resource) else host.getString(resource, *args)

    fun home(message: Int?, date: Long, name: String?, create: () -> Unit, check: () -> Unit,
             restore: () -> Unit, cloud: () -> Unit) = page(R.string.public_backup_title, host::finish) {
        if (message != null) note(string(message))
        addView(style.groupHeading(string(R.string.public_backup_last)))
        if (date == 0L) note(string(R.string.text_no_verified_backup_yet))
        else note(listOfNotNull(date(date), name?.let(::safeLabel)).joinToString("\n"))
        action(R.string.backup_create_gallery, true, create)
        addView(style.setting(string(R.string.backup_verify_gallery), null, VaultGlyph.CHECK, check))
        addView(style.setting(string(R.string.backup_restore_gallery), null, VaultGlyph.DOWNLOAD, restore))
        addView(style.setting(string(R.string.cloud_backup), null, VaultGlyph.ARROW, cloud))
        addView(style.text(string(R.string.backup_privacy_title), 14f, strong = true)
            .apply { setPadding(0, style.dp(12), 0, style.dp(4)) })
        note(string(R.string.backup_privacy_body))
        addView(style.groupHeading(string(R.string.backup_faq_title)))
        faq()
    }

    fun scope(inventory: PublicBackupMedia.Inventory, selected: PublicBackupMedia.Selection,
              cancel: () -> Unit, remember: (PublicBackupMedia.Selection) -> Unit, next: () -> Unit) {
        var selection = selected
        page(R.string.backup_create_gallery, cancel) {
            note(string(R.string.public_backup_access))
            if (inventory.unsupported > 0) note(string(R.string.public_backup_excluded, inventory.unsupported))
            option(R.string.public_backup_media, selection.media) {
                remember(selection.copy(media = it))
                scope(inventory, selection.copy(media = it), cancel, remember, next)
            }
            if (selection.media && inventory.albums.isNotEmpty()) {
                val value = selection.albums?.let { string(R.string.public_backup_selected, it.size) }
                    ?: string(R.string.public_backup_all)
                addView(style.setting(string(R.string.public_backup_albums), value, VaultGlyph.ALBUMS) {
                    albums(inventory.albums, selection.albums, {
                        scope(inventory, selection, cancel, remember, next)
                    }) {
                        remember(selection.copy(albums = it))
                        scope(inventory, selection.copy(albums = it), cancel, remember, next)
                    }
                })
            }
            option(R.string.text_favorites, selection.favorites) {
                selection = selection.copy(favorites = it)
                remember(selection)
            }
            option(R.string.public_backup_preferences, selection.preferences) {
                selection = selection.copy(preferences = it)
                remember(selection)
            }
            val problem = status()
            action(R.string.text_continue, true) {
                if ((selection.media && selection.albums?.isEmpty() != true) || selection.favorites || selection.preferences) next()
                else problem.text = string(R.string.public_backup_choose_scope)
            }
        }
    }

    private fun albums(albums: List<PublicBackupMedia.Album>, current: Set<PublicBackupMedia.Album>?,
                       cancel: () -> Unit, choose: (Set<PublicBackupMedia.Album>?) -> Unit) {
        val picked = current?.toMutableSet() ?: mutableSetOf()
        page(R.string.public_backup_albums, cancel) {
            action(R.string.public_backup_all, false) { choose(null) }
            val labels = albums.map { safeLabel(it.title) + "\n" + safeLabel(it.path) }
            val choices = ListView(host).apply {
                choiceMode = ListView.CHOICE_MODE_MULTIPLE
                adapter = object : ArrayAdapter<String>(host, android.R.layout.simple_list_item_multiple_choice, labels) {
                    override fun getView(position: Int, reused: View?, parent: android.view.ViewGroup): View =
                        (super.getView(position, reused, parent) as CheckedTextView).apply {
                            setTextColor(style.ink)
                            typeface = style.text("").typeface
                            textSize = 14f * style.factor
                            minimumHeight = style.touch
                            setPaddingRelative(style.dp(12), style.dp(6), style.dp(12), style.dp(6))
                            checkMarkTintList = ColorStateList.valueOf(style.accent)
                        }
                }
                albums.forEachIndexed { index, album -> if (album in picked) setItemChecked(index, true) }
                setOnItemClickListener { _, _, position, _ ->
                    if (isItemChecked(position)) picked.add(albums[position]) else picked.remove(albums[position])
                }
            }
            addView(choices, LinearLayout.LayoutParams(-1, style.dp(232)))
            action(R.string.text_done, true) { choose(picked.toSet()) }
        }
    }

    fun reviewCreate(manifest: PublicBackupArchive.Manifest, permission: Boolean, cancel: () -> Unit, next: () -> Unit) =
        page(R.string.backup_create_gallery, cancel) {
            summary(manifest)
            note(string(R.string.public_backup_estimate))
            note(string(R.string.public_backup_same_device))
            if (permission) {
                note(string(R.string.public_backup_original_access))
                action(R.string.copy_access, true, next)
            } else if (manifest.items.isEmpty() && manifest.albums.isEmpty() && manifest.preferences.isEmpty()) {
                note(string(R.string.public_backup_choose_scope))
            } else action(R.string.public_backup_destination, true, next)
            action(R.string.action_cancel, false, cancel)
        }

    fun chooseSecret(cancel: () -> Unit, submit: (CharArray, BackupUnlock) -> Unit) {
        val returnToChoice = { chooseSecret(cancel, submit) }
        page(R.string.backup_create_gallery, cancel) {
            addView(style.setting(string(R.string.text_backup_passphrase), string(R.string.text_protect_a_new_file_with_a_passphrase),
                VaultGlyph.LOCK) { password(returnToChoice, submit) })
            addView(style.setting(string(R.string.text_recovery_key), string(R.string.text_generate_a_key_for_a_new_encrypted_backup),
                VaultGlyph.KEY) { key(returnToChoice, submit) })
            action(R.string.action_cancel, false, cancel)
        }
    }

    private fun password(cancel: () -> Unit, submit: (CharArray, BackupUnlock) -> Unit) =
        page(R.string.text_backup_passphrase, cancel) {
            val first = secretField(R.string.text_backup_passphrase)
            val confirm = secretField(R.string.text_confirm_passphrase)
            action(R.string.backup_create_gallery, true) {
                val pass = extract(first)
                val second = extract(confirm)
                val valid = PortableBackup.acceptsPassphrase(pass) && pass.contentEquals(second)
                second.fill('\u0000')
                if (valid) submit(pass, BackupUnlock.PASSPHRASE)
                else {
                    pass.fill('\u0000')
                    confirm.error = string(R.string.text_check_the_length_and_confirmation)
                }
            }
            action(R.string.action_cancel, false, cancel)
        }

    private fun key(cancel: () -> Unit, submit: (CharArray, BackupUnlock) -> Unit) =
        page(R.string.text_save_your_recovery_key, cancel) {
            val key = BackupRecoveryKey.generate()
            recoveryKey = key
            note(string(R.string.public_backup_keep_body))
            addView(style.text(String(key), 16f, strong = true).apply {
                textDirection = View.TEXT_DIRECTION_LTR
                setTextIsSelectable(true)
                keyView = this
            })
            lateinit var go: View
            val saved = option(R.string.backup_key_saved, false) { go.isEnabled = it && recoveryKey === key }
            go = action(R.string.backup_create_gallery, true) {
                if (recoveryKey === key && saved.isChecked) submit(key.copyOf(), BackupUnlock.RECOVERY_KEY)
                else cancel()
            }
            go.isEnabled = false
            action(R.string.action_cancel, false, cancel)
        }

    fun askSecret(action: BackupAction, mode: BackupUnlock, cancel: () -> Unit, submit: (CharArray) -> Unit) =
        page(action.galleryTitle, cancel) {
            val label = if (mode == BackupUnlock.PASSPHRASE) R.string.text_backup_passphrase else R.string.text_recovery_key
            val field = secretField(label)
            action(R.string.backup_verify_gallery, true) {
                val secret = extract(field)
                if (secret.isEmpty()) field.error = string(label) else submit(secret)
            }
            action(R.string.action_cancel, false, cancel)
        }

    fun restoreReview(manifest: PublicBackupArchive.Manifest, names: Pair<String?, String?>,
                      cancel: () -> Unit, submit: (Int) -> Unit) = page(R.string.backup_restore_gallery, cancel) {
        summary(manifest)
        names.first?.let { note(safeLabel(it)) }
        note(string(R.string.public_backup_restore_target))
        var scope = 0
        for ((bit, label) in categories) {
            if (manifest.scope and bit != 0) option(label, false) {
                scope = if (it) scope or bit else scope and bit.inv()
            }
        }
        val problem = status()
        action(R.string.backup_restore_gallery, true) {
            if (scope == 0) problem.text = string(R.string.public_backup_choose_scope) else submit(scope)
        }
        action(R.string.action_cancel, false, cancel)
    }

    fun created(manifest: PublicBackupArchive.Manifest, names: Pair<String?, String?>, done: () -> Unit) =
        page(R.string.backup_created, done) {
            addView(style.groupHeading(string(R.string.public_backup_title)))
            summary(manifest)
            note(listOfNotNull(names.first, names.second).joinToString("\n", transform = ::safeLabel)
                .ifBlank { string(R.string.public_backup_saved_provider) })
            safety()
            action(R.string.text_done, true, done)
        }

    fun checked(manifest: PublicBackupArchive.Manifest, done: () -> Unit) = page(R.string.backup_checked, done) {
        addView(style.groupHeading(string(R.string.public_backup_title)))
        summary(manifest)
        note(string(R.string.public_backup_integrity))
        action(R.string.text_done, true, done)
    }

    fun restored(counts: PublicBackupOperation.Receipt, title: Int, done: () -> Unit) = page(title, done) {
        addView(style.groupHeading(string(R.string.public_backup_title)))
        note(string(R.string.public_backup_media_result, counts.published, counts.identical))
        if (counts.favorites + counts.unmatched + counts.ambiguous > 0)
            note(string(R.string.public_backup_favorite_result, counts.favorites, counts.unmatched, counts.ambiguous))
        if (counts.preferences > 0) note(string(R.string.public_backup_preferences_result, counts.preferences))
        if (counts.emptyAlbums > 0) note(string(R.string.public_backup_empty_albums, counts.emptyAlbums))
        if (counts.uncertain) note(string(R.string.public_backup_interrupted))
        action(R.string.text_done, true, done)
    }

    fun progress(action: BackupAction, cancel: () -> Unit) {
        page(action.galleryTitle, cancel) {
            val label = style.text(string(if (action == BackupAction.CREATE) R.string.public_backup_preparing
                else R.string.backup_checking), strong = true).apply {
                accessibilityLiveRegion = View.ACCESSIBILITY_LIVE_REGION_POLITE
            }
            val detail = style.text("", 13f, style.secondary)
            val bar = ProgressBar(host, null, android.R.attr.progressBarStyleHorizontal).apply {
                isIndeterminate = true
                max = 1000
                progressTintList = ColorStateList.valueOf(style.accent)
                indeterminateTintList = ColorStateList.valueOf(style.accent)
            }
            addView(label)
            addView(bar)
            addView(detail)
            progress = Progress(label, detail, bar)
            val cancelButton = action(R.string.action_cancel, false, cancel)
            val requestCancel = {
                cancel()
                cancelButton.isEnabled = false
                label.text = string(R.string.backup_cancelling)
            }
            cancelButton.setOnClickListener { requestCancel() }
            back = requestCancel
        }
    }

    fun updateProgress(stage: PublicBackupOperation.Stage, bytes: Long, total: Long, items: Int, count: Int) {
        val view = progress ?: return
        val title = string(when (stage) {
            PublicBackupOperation.Stage.PREPARING -> R.string.public_backup_preparing
            PublicBackupOperation.Stage.ENCRYPTING -> R.string.public_backup_encrypting
            PublicBackupOperation.Stage.WRITING -> R.string.public_backup_writing
            PublicBackupOperation.Stage.VERIFYING -> R.string.backup_checking
            PublicBackupOperation.Stage.DESTINATION -> R.string.public_backup_preparing_destination
            PublicBackupOperation.Stage.RESTORING -> R.string.public_backup_restoring
            PublicBackupOperation.Stage.SETTINGS -> R.string.public_backup_applying
            PublicBackupOperation.Stage.FINALIZING -> R.string.public_backup_finalizing
        })
        if (view.stage.text != title) view.stage.text = title
        view.bar.isIndeterminate = total == 0L && count == 0
        if (!view.bar.isIndeterminate) {
            val fraction = if (total > 0) bytes.toDouble() / total else items.toDouble() / count
            view.bar.progress = (fraction * 1000).toInt().coerceIn(0, 1000)
        }
        view.detail.text = if (count > 0) string(R.string.public_backup_progress, items, count,
            Formatter.formatShortFileSize(host, bytes), Formatter.formatShortFileSize(host, total)) else ""
    }

    private fun page(title: Int, goBack: () -> Unit, build: LinearLayout.() -> Unit) {
        clearSecrets()
        progress = null
        back = goBack
        val scroll = ReadableScrollView(host, style.dp(680)).apply {
            isFillViewport = true
            setBackgroundColor(style.surface)
            clipToPadding = false
            applySecurityInsets()
        }
        val content = LinearLayout(host).apply {
            orientation = LinearLayout.VERTICAL
            val gutter = style.dp(NuviaVisualTheme.GUTTER)
            setPadding(gutter, style.dp(12), gutter, style.dp(20))
            addView(VaultGlyph.BACK.view(host, style.ink, 22).apply {
                contentDescription = string(R.string.public_backup_back)
                isFocusable = true
                isClickable = true
                background = style.flatRipple(style.surface, 10)
                setOnClickListener { back() }
            }, LinearLayout.LayoutParams(style.touch, style.touch))
            addView(style.text(string(title), 26f, strong = true).apply {
                isAccessibilityHeading = true
                setPadding(0, style.dp(3), 0, style.dp(12))
            })
            build()
        }
        scroll.addView(content, FrameLayout.LayoutParams(-1, -2, Gravity.TOP or Gravity.CENTER_HORIZONTAL))
        host.setAdaptiveContentView(scroll)
        host.protectContent()
        scroll.requestApplyInsets()
    }

    fun wrongType(kind: CloudArchiveKind, cancel: () -> Unit, choose: () -> Unit) =
        page(kind.wrongTitle, cancel) {
            note(string(kind.wrongBody))
            action(R.string.backup_choose_another, true, choose)
            action(R.string.action_cancel, false, cancel)
        }

    private val BackupAction.galleryTitle: Int get() = when (this) {
        BackupAction.CREATE -> R.string.backup_create_gallery
        BackupAction.VERIFY -> R.string.backup_verify_gallery
        BackupAction.RESTORE -> R.string.backup_restore_gallery
    }

    private fun LinearLayout.summary(manifest: PublicBackupArchive.Manifest) {
        val totals = string(R.string.backup_contents, manifest.mediaCount, manifest.albums.size)
        val breakdown = string(R.string.public_backup_summary, date(manifest.date),
            Formatter.formatFileSize(host, manifest.mediaBytes), manifest.favoriteCount)
        addView(style.infoPanel(totals, breakdown))
        note(categories.filter { (bit, _) -> manifest.scope and bit != 0 }.joinToString(" · ") { string(it.second) })
    }

    private fun LinearLayout.safety() {
        val panel = LinearLayout(host).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.TOP
            background = style.flat(style.recessed, 12)
            setPaddingRelative(style.dp(12), style.dp(12), style.dp(12), style.dp(12))
            addView(VaultGlyph.SHIELD.view(host, style.secondary, 18).apply {
                importantForAccessibility = View.IMPORTANT_FOR_ACCESSIBILITY_NO
            }, LinearLayout.LayoutParams(style.dp(24), style.dp(26)))
            addView(LinearLayout(host).apply {
                orientation = LinearLayout.VERTICAL
                setPaddingRelative(style.dp(8), 0, 0, 0)
                addView(style.text(string(R.string.backup_safety_title), 14f, strong = true))
                addView(style.text(string(R.string.public_backup_keep_body), 13f, style.secondary))
            }, LinearLayout.LayoutParams(0, -2, 1f))
        }
        addView(panel, LinearLayout.LayoutParams(-1, -2).apply { bottomMargin = style.dp(8) })
    }

    private fun LinearLayout.faq() {
        var opened: Pair<View, View>? = null
        for ((q, a) in listOf(
            R.string.backup_gallery_q1 to R.string.backup_gallery_a1,
            R.string.backup_gallery_q2 to R.string.backup_gallery_a2,
            R.string.backup_gallery_q3 to R.string.backup_gallery_a3,
            R.string.backup_gallery_q4 to R.string.backup_privacy_body,
        )) {
            addView(View(host).apply { setBackgroundColor(style.outline) }, -1, style.dp(1))
            val text = style.text(string(a), 14f, style.secondary).apply {
                visibility = View.GONE
                setPaddingRelative(style.dp(10), 0, style.dp(10), style.dp(12))
            }
            val row = style.setting(string(q), null, VaultGlyph.INFO) {}
            val arrow = row.getChildAt(row.childCount - 1)
            fun signal(expanded: Boolean) {
                row.isSelected = expanded
                ViewCompat.setStateDescription(row, string(if (expanded) R.string.public_backup_expanded else R.string.public_backup_collapsed))
                val angle = if (!expanded) 0f else if (layoutDirection == View.LAYOUT_DIRECTION_RTL) -90f else 90f
                if (NuviaVisualTheme.reducedMotion(host)) arrow.rotation = angle
                else arrow.animate().rotation(angle).setDuration(140).start()
            }
            signal(false)
            row.setOnClickListener {
                val same = opened?.first === row
                opened?.let { (old, body) ->
                    body.visibility = View.GONE
                    old.isSelected = false
                    ViewCompat.setStateDescription(old, string(R.string.public_backup_collapsed))
                    (old as LinearLayout).getChildAt(old.childCount - 1).rotation = 0f
                }
                opened = if (same) null else row to text
                signal(!same)
                if (!same) text.visibility = View.VISIBLE
            }
            addView(row)
            addView(text)
        }
    }

    private fun LinearLayout.note(message: String) = addView(style.text(message, 14f, style.secondary).apply {
        setPadding(0, style.dp(6), 0, style.dp(10))
    })

    private fun LinearLayout.status(): TextView = style.text("", 14f, style.error).apply {
        accessibilityLiveRegion = View.ACCESSIBILITY_LIVE_REGION_ASSERTIVE
        addView(this)
    }

    private fun LinearLayout.option(label: Int, selected: Boolean, set: (Boolean) -> Unit): CheckBox =
        CheckBox(host).apply {
            text = string(label)
            setTextColor(style.ink)
            typeface = style.text("").typeface
            textSize = 15f * style.factor
            minimumHeight = style.touch
            buttonTintList = ColorStateList.valueOf(style.accent)
            isChecked = selected
            setOnCheckedChangeListener { _, checked -> set(checked) }
            addView(this)
        }

    private fun LinearLayout.action(label: Int, primary: Boolean, run: () -> Unit): View =
        style.button(string(label), primary, run).also {
            addView(it, LinearLayout.LayoutParams(-1, -2).apply { topMargin = style.dp(8) })
        }

    private fun LinearLayout.secretField(label: Int): EditText = EditText(host).apply {
        hint = string(label)
        setTextColor(style.ink)
        setHintTextColor(style.secondary)
        typeface = style.text("").typeface
        textSize = 16f * style.factor
        inputType = InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_VARIATION_PASSWORD
        importantForAutofill = View.IMPORTANT_FOR_AUTOFILL_NO
        isSaveEnabled = false
        filters = arrayOf(InputFilter.LengthFilter(256))
        minimumHeight = style.touch
        addView(this)
        fields = fields + this
    }

    private fun extract(field: EditText): CharArray = CharArray(field.text.length) { field.text[it] }

    fun clearSecrets() {
        fields.forEach { it.text?.clear() }
        fields = emptyList()
        recoveryKey?.fill('\u0000')
        recoveryKey = null
        keyView?.text = ""
        keyView = null
    }

    private fun safeLabel(raw: String): String = BidiFormatter.getInstance().unicodeWrap(raw.take(255).filterNot {
        it.isISOControl() || Character.getType(it) == Character.FORMAT.toInt()
    })

    private fun date(value: Long): String = DateFormat.getDateTimeInstance(DateFormat.MEDIUM, DateFormat.SHORT,
        host.resources.configuration.locales[0]).format(Date(value))

    private companion object {
        val categories = listOf(
            PublicBackupArchive.MEDIA to R.string.public_backup_media,
            PublicBackupArchive.FAVORITES to R.string.text_favorites,
            PublicBackupArchive.PREFERENCES to R.string.public_backup_preferences,
        )
    }
}
