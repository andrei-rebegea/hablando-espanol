package dev.hablandoespanol.profile.internal;

import dev.hablandoespanol.profile.CefrLevel;
import dev.hablandoespanol.profile.Profile;
import dev.hablandoespanol.profile.ProfileDraft;
import org.springframework.format.annotation.DateTimeFormat;

import java.time.LocalDate;

/** Form backing object of the create and edit pages. */
public class ProfileForm {

    private String name;
    private CefrLevel currentLevel;
    private CefrLevel targetLevel;
    @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
    private LocalDate targetDate;
    private boolean castilian = true;

    static ProfileForm of(Profile p) {
        var form = new ProfileForm();
        form.name = p.name();
        form.currentLevel = p.currentLevel();
        form.targetLevel = p.targetLevel();
        form.targetDate = p.targetDate();
        form.castilian = p.castilian();
        return form;
    }

    ProfileDraft toDraft() {
        return new ProfileDraft(name, currentLevel, targetLevel, targetDate, castilian);
    }

    public String getName() { return name; }
    public void setName(String name) { this.name = name; }
    public CefrLevel getCurrentLevel() { return currentLevel; }
    public void setCurrentLevel(CefrLevel currentLevel) { this.currentLevel = currentLevel; }
    public CefrLevel getTargetLevel() { return targetLevel; }
    public void setTargetLevel(CefrLevel targetLevel) { this.targetLevel = targetLevel; }
    public LocalDate getTargetDate() { return targetDate; }
    public void setTargetDate(LocalDate targetDate) { this.targetDate = targetDate; }
    public boolean isCastilian() { return castilian; }
    public void setCastilian(boolean castilian) { this.castilian = castilian; }
}
