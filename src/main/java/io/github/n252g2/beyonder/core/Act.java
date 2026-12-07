package io.github.n252g2.beyonder.core;

/**
 * Something a Beyonder does that counts as acting out one Sequence of their pathway, and so
 * digests that Sequence's potion. Only a Beyonder of exactly that pathway and Sequence digests by
 * it: a Clown no longer digests by divining like a Seer.
 *
 * @param id        names the act; repeating the same act soon after counts for less
 * @param pathway   whose role it is
 * @param sequence  which Sequence's role
 * @param amount    digestion it gives at full value, in percent, before the Sequence's pace
 * @param steady    true for acts kept up over time (like observing with Spirit Vision), which
 *                  never go stale
 */
public record Act(String id, Pathway pathway, int sequence, float amount, boolean steady) {
    public static Act of(String id, Pathway pathway, int sequence, float amount) {
        return new Act(id, pathway, sequence, amount, false);
    }

    public static Act steady(String id, Pathway pathway, int sequence, float amount) {
        return new Act(id, pathway, sequence, amount, true);
    }
}
