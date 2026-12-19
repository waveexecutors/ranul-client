package dev.ranul.client.module.modules;

import dev.ranul.client.module.Module;

import java.util.ArrayDeque;

public class CpsModule extends Module {
    private final ArrayDeque<Long> left = new ArrayDeque<Long>(), right = new ArrayDeque<Long>();
    public CpsModule() { super("CPS", "Clicks per second (left | right)", true, true, 0.01f, 0.09f); }

    public void click(int button) {
        if (button == 0) left.add(System.currentTimeMillis());
        else if (button == 1) right.add(System.currentTimeMillis());
    }
    public int leftCps() { return count(left); }
    public int rightCps() { return count(right); }
    private int count(ArrayDeque<Long> q) {
        long now = System.currentTimeMillis();
        while (!q.isEmpty() && now - q.peekFirst() > 1000) q.pollFirst();
        return q.size();
    }
    @Override public void render(float pt) { textBox("CPS: " + leftCps() + " | " + rightCps()); }
}