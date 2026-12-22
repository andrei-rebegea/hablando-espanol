package dev.hablandoespanol.profile.internal;

import dev.hablandoespanol.profile.CefrLevel;
import dev.hablandoespanol.profile.CurrentProfile;
import dev.hablandoespanol.profile.Profile;
import dev.hablandoespanol.profile.ProfileError;
import dev.hablandoespanol.profile.ProfileService;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PostMapping;

import java.util.Arrays;
import java.util.List;

/** Create, edit and delete pages of learner profiles. The chooser lives in the web module. */
@Controller
class ProfileController {

    private final ProfileService profiles;
    private final CurrentProfile current;

    ProfileController(ProfileService profiles, CurrentProfile current) {
        this.profiles = profiles;
        this.current = current;
    }

    @ModelAttribute("currentLevels")
    List<CefrLevel> currentLevels() {
        return Arrays.stream(CefrLevel.values()).filter(CefrLevel::allowedAsCurrent).toList();
    }

    @ModelAttribute("targetLevels")
    List<CefrLevel> targetLevels() {
        return Arrays.stream(CefrLevel.values()).filter(CefrLevel::allowedAsTarget).toList();
    }

    @GetMapping("/profiles/new")
    String createForm(Model model) {
        model.addAttribute("form", new ProfileForm());
        return form(model, false);
    }

    @PostMapping("/profiles/new")
    String create(@ModelAttribute("form") ProfileForm form, BindingResult binding, Model model) {
        if (!binding.hasErrors()) {
            reject(binding, profiles.validate(form.toDraft(), null));
        }
        if (binding.hasErrors()) {
            return form(model, false);
        }
        Profile created = profiles.create(form.toDraft());
        current.choose(created.id());
        return "redirect:/lessons";
    }

    @GetMapping("/profile/edit")
    String editForm(Model model) {
        model.addAttribute("form", ProfileForm.of(current.require()));
        return form(model, true);
    }

    @PostMapping("/profile/edit")
    String edit(@ModelAttribute("form") ProfileForm form, BindingResult binding, Model model) {
        long id = current.require().id();
        if (!binding.hasErrors()) {
            reject(binding, profiles.validate(form.toDraft(), id));
        }
        if (binding.hasErrors()) {
            return form(model, true);
        }
        profiles.update(id, form.toDraft());
        return "redirect:/lessons";
    }

    @GetMapping("/profile/delete")
    String confirmDelete(Model model) {
        model.addAttribute("profile", current.require());
        return "profile/delete";
    }

    @PostMapping("/profile/delete")
    String delete() {
        profiles.delete(current.require().id());
        current.clear();
        return "redirect:/";
    }

    private static String form(Model model, boolean editing) {
        model.addAttribute("editing", editing);
        return "profile/form";
    }

    private static void reject(BindingResult binding, List<ProfileError> errors) {
        errors.forEach(e -> binding.rejectValue(e.field(), e.code()));
    }
}
