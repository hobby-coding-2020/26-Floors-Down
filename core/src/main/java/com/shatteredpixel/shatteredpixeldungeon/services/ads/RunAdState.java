/*
 * Shadow Pixel Dungeon
 * Copyright (C) 2026 Shadow Pixel Dungeon contributors
 * GPLv3 or later. See LICENSE.txt.
 */
package com.shatteredpixel.shatteredpixeldungeon.services.ads;

import com.watabou.utils.Bundle;
import com.watabou.utils.PlatformSupport;
import java.util.UUID;

/** Optional, versioned per-run state. Missing or invalid data never opts an old run in. */
public final class RunAdState {
    public static final String KEY = "rewarded_ads";
    public enum Death { NONE, OFFER, WATCHING, EARNED, APPLIED, ENDING, CLEANED, ANKH, ANKH_APPLIED }
    public Death death = Death.NONE;
    public boolean reviveUsed;
    public String reviveRequest = "";
    public Class deathCause;
    public java.util.LinkedHashSet<String> deathBadges = new java.util.LinkedHashSet<>();
    public Bundle bones;
    private int schema = 2;
    public enum Choice { INELIGIBLE, OFFER, WATCHING, EARNED, APPLIED, SKIPPED }
    public final String runId;
    public final int slot;
    public Choice choice;
    public String requestId = "";
    public long transaction;
    // Runtime only: an applied inventory is not durable until its composite checkpoint succeeds.
    boolean unsaved;

    // Only the live run owns this acknowledgement. Disk recovery uses the last committed phase.
    PlatformSupport.RewardSave writing;
    void retryRewardSave() {
        if (writing != null && !writing.pending() && !writing.saved()) writing.retry();
    }

    private RunAdState(String runId, int slot, Choice choice) {
        this.runId = runId;
        this.slot = slot;
        this.choice = choice;
    }

    public static RunAdState newRun(int slot, boolean enabled, boolean daily, boolean replay,
                                    String seed, int challenges) {
        return new RunAdState(UUID.randomUUID().toString(), slot,
                enabled && !daily && !replay && seed != null && seed.isEmpty() && challenges == 0
                        ? Choice.OFFER : Choice.INELIGIBLE);
    }

    public void upgrade() { schema = 2; }

    public Bundle bundle() {
        Bundle b = new Bundle();
        b.put("schema", schema);
        b.put("run", runId);
        b.put("slot", slot);
        b.put("choice", choice.name());
        b.put("request", requestId);
        b.put("transaction", transaction);
        if (schema >= 2) {
            b.put("death", death.name());
            b.put("revive_used", reviveUsed);
            b.put("revive_request", reviveRequest);
            if (deathCause != null) b.put("death_cause", deathCause);
            b.put("death_badges", deathBadges.toArray(new String[0]));
            if (bones != null) b.put("bones", bones);
        }
        return b;
    }

    public static RunAdState restore(Bundle b, int slot) {
        try {
            if (b.isNull() || !b.contains("schema") || (b.getInt("schema") != 1 && b.getInt("schema") != 2)
                    || !b.contains("slot") || b.getInt("slot") != slot || slot < 1
                    || !b.contains("transaction") || b.getLong("transaction") < 0
                    || !b.contains("request")) return null;
            String id = b.getString("run");
            if (!UUID.fromString(id).toString().equals(id)) return null;
            Choice choice = Choice.valueOf(b.getString("choice"));
            String request = b.getString("request");
            if (!request.isEmpty() && !UUID.fromString(request).toString().equals(request)) return null;
            if ((choice == Choice.WATCHING || choice == Choice.EARNED || choice == Choice.APPLIED)
                    && request.isEmpty()) return null;
            RunAdState state = new RunAdState(id, slot, choice);
            state.schema = b.getInt("schema");
            if (state.schema >= 2) {
                state.death = Death.valueOf(b.getString("death"));
                state.reviveUsed = b.getBoolean("revive_used");
                state.reviveRequest = b.getString("revive_request");
                if (!state.reviveRequest.isEmpty() && !UUID.fromString(state.reviveRequest).toString().equals(state.reviveRequest)) return null;
                if ((state.death == Death.WATCHING || state.death == Death.EARNED || state.death == Death.APPLIED) && state.reviveRequest.isEmpty()) return null;
                if (state.death == Death.APPLIED && !state.reviveUsed) return null;
                if (state.death != Death.NONE && choice == Choice.INELIGIBLE) return null;
                state.deathCause = b.contains("death_cause") ? b.getClass("death_cause") : null;
                String[] candidates = b.getStringArray("death_badges");
                if (candidates == null) return null;
                for (String badge : candidates) {
                    if (!badge.startsWith("DEATH_FROM_")) return null;
                    com.shatteredpixel.shatteredpixeldungeon.Badges.Badge.valueOf(badge);
                    state.deathBadges.add(badge);
                }
                state.bones = b.contains("bones") ? b.getBundle("bones") : null;
                if (state.death != Death.NONE && state.deathCause == null) return null;
                if (state.death == Death.CLEANED && state.bones == null) return null;
            }
            state.requestId = request;
            state.transaction = b.getLong("transaction");
            // Reject coerced numeric/boolean/object values as well as missing fields.
            // This optional v1 schema is written canonically; unknown schemas fail closed.
            if (!state.bundle().canonicalString().equals(b.canonicalString())) return null;
            return state;
        } catch (RuntimeException malformed) {
            return null;
        }
    }
}
