/**
 * Profile module: learner profiles without passwords (level, target, target date, Castilian option) and the
 * {@link dev.hablandoespanol.profile.CurrentProfile} abstraction that tells other modules who is learning.
 * Publishes {@link dev.hablandoespanol.profile.ProfileDeleted}.
 */
@org.springframework.modulith.ApplicationModule(displayName = "Learner profiles")
package dev.hablandoespanol.profile;
