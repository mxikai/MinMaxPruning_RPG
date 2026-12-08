package rpg.party;

/** One cat's move on its turn: what it does and to whom. */
public final class Action {

    public enum Type { ATTACK, SKILL, DEFEND, ITEM }

    public final Type type;
    /** Index of the target cat in the battle (-1 for DEFEND). */
    public final int target;

    public Action(Type type, int target) {
        this.type = type;
        this.target = target;
    }

    @Override
    public boolean equals(Object o) {
        return o instanceof Action && ((Action) o).type == type && ((Action) o).target == target;
    }

    @Override
    public int hashCode() {
        return type.hashCode() * 31 + target;
    }

    @Override
    public String toString() {
        return target < 0 ? type.toString() : type + "->" + target;
    }
}