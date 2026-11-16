package com.biblia.estudo.ui.settings;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.BaseAdapter;
import android.widget.ListView;
import android.widget.TextView;
import android.widget.Toast;

import com.biblia.estudo.R;
import com.biblia.estudo.app.BibliaApplication;
import com.biblia.estudo.app.ThemeManager;
import com.biblia.estudo.utils.BackupManager;
import com.biblia.estudo.utils.NavigationHelper;

import java.io.File;
import java.util.ArrayList;
import java.util.List;

public class SettingsActivity extends Activity {

    private static final int REQUEST_PICK_BACKUP = 1001;

    private ListView settingsList;
    private SettingsAdapter adapter;
    private ThemeManager themeManager;
    private LayoutInflater inflater;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        themeManager = BibliaApplication.getThemeManager();
        themeManager.applyTheme(this);
        setContentView(R.layout.activity_settings);
        inflater = LayoutInflater.from(this);

        settingsList = findViewById(R.id.settingsRecycler);
        adapter = new SettingsAdapter();
        settingsList.setAdapter(adapter);

        NavigationHelper.setupBottomNav(this, R.id.navMore);

        settingsList.setOnItemClickListener((parent, view, position, id) -> {
            switch (position) {
                case 0: showThemeDialog(); break;
                case 1: showFontSizeDialog(); break;
                case 2: showFontFamilyDialog(); break;
                case 3: showLineSpacingDialog(); break;
                case 4: toggleBoolean(BibliaApplication.KEY_SHOW_VERSE_NUMBERS,
                        R.string.settings_show_verse_numbers); break;
                case 5: toggleBoolean(BibliaApplication.KEY_SHOW_NOTES,
                        R.string.settings_show_notes); break;
                case 6: toggleBoolean(BibliaApplication.KEY_SHOW_COMMENTARIES,
                        R.string.settings_show_commentaries); break;
                case 7: toggleBoolean(BibliaApplication.KEY_SHOW_CROSS_REFS,
                        R.string.settings_show_cross_refs); break;
                case 8: showScrollModeDialog(); break;
                case 9: exportBackup(); break;
                case 10: pickBackupFile(); break;
                case 11: resetSettings(); break;
                case 12: showAboutDialog(); break;
            }
        });
    }

    @Override
    protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (requestCode == REQUEST_PICK_BACKUP && resultCode == RESULT_OK && data != null) {
            Uri uri = data.getData();
            if (uri != null) {
                importBackup(uri.getPath());
            }
        }
    }

    private void showThemeDialog() {
        String[] themes = {"Claro", "Escuro", "Sépia", "Preto AMOLED", "Branco (Papel)"};
        int current = themeManager.getCurrentTheme();
        new AlertDialog.Builder(this)
                .setTitle(R.string.settings_theme)
                .setSingleChoiceItems(themes, current, (dialog, which) -> {
                    themeManager.setTheme(which);
                    dialog.dismiss();
                    recreate();
                })
                .show();
    }

    private void showFontSizeDialog() {
        String[] sizes = {"14", "16", "18", "20", "22", "24", "28", "32", "36"};
        int current = themeManager.getFontSize();
        int idx = java.util.Arrays.asList(sizes).indexOf(String.valueOf(current));
        new AlertDialog.Builder(this)
                .setTitle(R.string.settings_font_size)
                .setSingleChoiceItems(new String[]{"Muito Pequeno", "Pequeno", "Médio", "Grande", "Muito Grande",
                        "Extra Grande", "Enorme", "Gigante", "Máximo"},
                        idx >= 0 ? idx : 1, (dialog, which) -> {
                            themeManager.setFontSize(Integer.parseInt(sizes[which]));
                            dialog.dismiss();
                            adapter.notifyDataSetChanged();
                        })
                .show();
    }

    private void showFontFamilyDialog() {
        String[] families = {getString(R.string.settings_font_serif), getString(R.string.settings_font_sans_serif)};
        new AlertDialog.Builder(this)
                .setTitle(R.string.settings_font_family)
                .setSingleChoiceItems(families, themeManager.getFontFamily(), (dialog, which) -> {
                    themeManager.setFontFamily(which);
                    dialog.dismiss();
                    adapter.notifyDataSetChanged();
                })
                .show();
    }

    private void showLineSpacingDialog() {
        new AlertDialog.Builder(this)
                .setTitle(R.string.settings_line_spacing)
                .setSingleChoiceItems(new String[]{"Compacto", "Normal", "Confortável", "Amplo", "Muito Amplo"},
                        spacingIndex(themeManager.getLineSpacing()),
                        (dialog, which) -> {
                            float[] spacings = {1.0f, 1.2f, 1.5f, 1.8f, 2.0f};
                            themeManager.setLineSpacing(spacings[which]);
                            dialog.dismiss();
                            adapter.notifyDataSetChanged();
                        })
                .show();
    }

    private void toggleBoolean(String key, int titleResId) {
        boolean current = BibliaApplication.getAppPreferences()
                .getBoolean(key, true);
        new AlertDialog.Builder(this)
                .setTitle(getString(titleResId))
                .setMessage("Deseja ativar ou desativar esta opção?")
                .setPositiveButton("Ativar", (dialog, which) -> {
                    BibliaApplication.getAppPreferences().edit().putBoolean(key, true).apply();
                    adapter.notifyDataSetChanged();
                })
                .setNegativeButton("Desativar", (dialog, which) -> {
                    BibliaApplication.getAppPreferences().edit().putBoolean(key, false).apply();
                    adapter.notifyDataSetChanged();
                })
                .setNeutralButton("Cancelar", null)
                .show();
    }

    private void showScrollModeDialog() {
        String[] modes = {"Contínua", "Por Capítulo"};
        int current = themeManager.getScrollMode();
        new AlertDialog.Builder(this)
                .setTitle(R.string.settings_scroll_mode)
                .setSingleChoiceItems(modes, current, (dialog, which) -> {
                    themeManager.setScrollMode(which);
                    dialog.dismiss();
                    adapter.notifyDataSetChanged();
                })
                .show();
    }

    private void exportBackup() {
        try {
            BackupManager bm = new BackupManager(this);
            String path = bm.exportToJson();
            Toast.makeText(this, "Backup criado: " + path, Toast.LENGTH_LONG).show();
        } catch (Exception e) {
            Toast.makeText(this, "Erro ao criar backup: " + e.getMessage(), Toast.LENGTH_LONG).show();
        }
    }

    private void pickBackupFile() {
        Intent intent = new Intent(Intent.ACTION_OPEN_DOCUMENT);
        intent.addCategory(Intent.CATEGORY_OPENABLE);
        intent.setType("application/json");
        startActivityForResult(intent, REQUEST_PICK_BACKUP);
    }

    private void importBackup(String path) {
        try {
            File file = new File(path);
            if (!file.exists()) {
                Toast.makeText(this, "Arquivo não encontrado", Toast.LENGTH_SHORT).show();
                return;
            }
            BackupManager bm = new BackupManager(this);
            bm.importFromJson(file);
            Toast.makeText(this, "Backup restaurado com sucesso", Toast.LENGTH_LONG).show();
            adapter.notifyDataSetChanged();
        } catch (Exception e) {
            Toast.makeText(this, "Erro ao restaurar backup: " + e.getMessage(), Toast.LENGTH_LONG).show();
        }
    }

    private void resetSettings() {
        new AlertDialog.Builder(this)
                .setTitle(R.string.settings_reset)
                .setMessage("Todas as configurações serão redefinidas para os valores padrão. Esta ação não pode ser desfeita.")
                .setPositiveButton("Redefinir", (dialog, which) -> {
                    BibliaApplication.getAppPreferences().edit().clear().apply();
                    adapter.notifyDataSetChanged();
                    Toast.makeText(this, "Configurações redefinidas", Toast.LENGTH_SHORT).show();
                })
                .setNegativeButton("Cancelar", null)
                .show();
    }

    private void showAboutDialog() {
        String sobre = getString(R.string.about_version) + "\n\n"
                + getString(R.string.about_credits) + "\n\n"
                + getString(R.string.about_copyright) + "\n\n"
                + getString(R.string.about_license) + "\n\n"
                + getString(R.string.about_content_disclaimer);
        new AlertDialog.Builder(this)
                .setTitle(R.string.title_about)
                .setMessage(sobre)
                .setPositiveButton("OK", null)
                .show();
    }

    private int spacingIndex(float spacing) {
        float[] spacings = {1.0f, 1.2f, 1.5f, 1.8f, 2.0f};
        for (int i = 0; i < spacings.length; i++) {
            if (Math.abs(spacings[i] - spacing) < 0.01f) return i;
        }
        return 2;
    }

    // Adicionar setter de scroll mode ao ThemeManager (chamado abaixo via reflexão não é necessário,
    // mas precisa existir no ThemeManager. Veremos se já existe; se não, adicionamos.)

    class SettingsAdapter extends BaseAdapter {
        List<SettingsItem> items;
        private String[] icons = {"☀", "A", "A", "¶", "#", "📝", "💬", "🔗", "📜", "💾", "📂", "🔄", "ℹ"};

        SettingsAdapter() {
            items = new ArrayList<>();
            items.add(new SettingsItem("Tema", "Claro / Escuro / Sépia / AMOLED", true));
            items.add(new SettingsItem("Tamanho da Fonte", String.valueOf(themeManager.getFontSize()) + "sp", true));
            items.add(new SettingsItem("Família da Fonte", themeManager.getFontFamily() == 0 ? "Com Serifa" : "Sem Serifa", true));
            items.add(new SettingsItem("Espaçamento", String.valueOf(themeManager.getLineSpacing()), true));
            items.add(new SettingsItem("Mostrar Números dos Versículos", themeManager.showVerseNumbers() ? "Ativado" : "Desativado", true));
            items.add(new SettingsItem("Mostrar Notas", themeManager.showNotes() ? "Ativado" : "Desativado", true));
            items.add(new SettingsItem("Mostrar Comentários", themeManager.showCommentaries() ? "Ativado" : "Desativado", true));
            items.add(new SettingsItem("Mostrar Referências Cruzadas", themeManager.showCrossReferences() ? "Ativado" : "Desativado", true));
            items.add(new SettingsItem("Modo de Rolagem", themeManager.getScrollMode() == 0 ? "Contínua" : "Por Capítulo", true));
            items.add(new SettingsItem("Exportar Backup", "Salvar configurações e notas", true));
            items.add(new SettingsItem("Importar Backup", "Restaurar de arquivo", true));
            items.add(new SettingsItem("Redefinir Configurações", "Voltar aos valores padrão", true));
            items.add(new SettingsItem("Sobre", "Versão, créditos e licença", true));
        }

        @Override public int getCount() { return items.size(); }
        @Override public Object getItem(int pos) { return items.get(pos); }
        @Override public long getItemId(int pos) { return pos; }

        @Override
        public View getView(int pos, View convertView, ViewGroup parent) {
            if (convertView == null) {
                convertView = inflater.inflate(R.layout.list_item_settings, parent, false);
            }
            SettingsItem item = items.get(pos);
            ((TextView) convertView.findViewById(R.id.settingsIcon)).setText(icons[pos]);
            ((TextView) convertView.findViewById(R.id.settingsTitle)).setText(item.title);
            TextView subtitleView = convertView.findViewById(R.id.settingsSubtitle);
            if (item.subtitle != null && !item.subtitle.isEmpty()) {
                subtitleView.setText(item.subtitle);
                subtitleView.setVisibility(View.VISIBLE);
            } else {
                subtitleView.setVisibility(View.GONE);
            }
            return convertView;
        }
    }

    class SettingsItem {
        String title, subtitle;
        boolean clickable;
        SettingsItem(String t, String s, boolean c) { title = t; subtitle = s; clickable = c; }
    }
}
