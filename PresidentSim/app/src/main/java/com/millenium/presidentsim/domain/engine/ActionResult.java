package com.millenium.presidentsim.domain.engine;

import com.millenium.presidentsim.domain.model.GameState;

/** Result of a player action: the (possibly new) state plus an optional error message. */
public class ActionResult {
    public final GameState state;
    public final String error;

    public ActionResult(GameState state, String error) {
        this.state = state;
        this.error = error;
    }

    public static ActionResult ok(GameState s) { return new ActionResult(s, null); }
    public static ActionResult fail(GameState s, String err) { return new ActionResult(s, err); }
}
