package com.softsystems.simplebrowser.model;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * The sidebar: sections (COLLECTIONS, CATEGORIES, PLACES...) holding nodes, which may hold child
 * nodes. Sections fold; nodes with children expand. One node is selected. {@link #rows()} is what
 * is drawn, top to bottom.
 */
public final class SideTree {
    /** One drawn line: a section header (depth -1) or a node at a depth from 0. */
    public record Row(String id, String label, int depth, boolean section, boolean expandable, boolean expanded,
                      int count) {
    }

    /** A child node to add: its id, label and item count (negative: none shown). */
    public record Child(String id, String label, int count) {
    }

    /** A node with its own children, for {@link #tree}. */
    public record Branch(String id, String label, int count, List<Branch> children) {
    }

    private static final class Node {
        final String id;
        final String label;
        final boolean section;
        final List<Node> children = new ArrayList<>();
        boolean expanded;
        boolean mayHaveChildren; // shows an arrow before its children are known
        int count = -1;

        Node(String id, String label, boolean section) {
            this.id = id;
            this.label = label;
            this.section = section;
        }
    }

    private final List<Node> sections = new ArrayList<>();
    private final Map<String, Node> byId = new LinkedHashMap<>();
    private final List<Row> rows = new ArrayList<>();
    private String selected;

    /** Adds a section, open. */
    public void section(String id, String label) {
        Node n = new Node(id, label, true);
        n.expanded = true;
        sections.add(n);
        byId.put(id, n);
        rebuild();
    }

    /** Adds a node under a section or a node; {@code mayHaveChildren} shows its arrow before they are known. */
    public void node(String parentId, String id, String label, boolean mayHaveChildren) {
        Node parent = byId.get(parentId);
        if (parent == null || byId.containsKey(id)) return;
        Node n = new Node(id, label, false);
        n.mayHaveChildren = mayHaveChildren;
        parent.children.add(n);
        byId.put(id, n);
        rebuild();
    }

    /** Replaces a node's children. */
    public void children(String parentId, List<Child> children) {
        children(parentId, children, false);
    }

    /** As {@link #children(String, List)}; with {@code mayHaveChildren} each child shows an arrow before its own are known. */
    public void children(String parentId, List<Child> children, boolean mayHaveChildren) {
        Node parent = byId.get(parentId);
        if (parent == null) return;
        for (Node old : parent.children) forget(old);
        List<Node> fresh = new ArrayList<>();
        for (Child c : children) {
            Node n = new Node(c.id(), c.label(), false);
            n.count = c.count();
            n.mayHaveChildren = mayHaveChildren;
            fresh.add(n);
            byId.put(n.id, n);
        }
        parent.children.clear();
        parent.children.addAll(fresh);
        rebuild();
    }

    /**
     * Replaces everything under a section or node with a tree of nodes. A node keeps being expanded,
     * and stays selected, if its id is in the new tree.
     */
    public void tree(String parentId, List<Branch> branches) {
        Node parent = byId.get(parentId);
        if (parent == null) return;
        Set<String> open = new HashSet<>();
        for (Node old : parent.children) collectOpen(old, open);
        String keep = selected;
        for (Node old : parent.children) forget(old);
        parent.children.clear();
        for (Branch b : branches) {
            Node n = build(b, open);
            if (n != null) parent.children.add(n);
        }
        if (keep != null && byId.containsKey(keep)) selected = keep;
        rebuild();
    }

    private static void collectOpen(Node n, Set<String> open) {
        if (n.expanded) open.add(n.id);
        for (Node c : n.children) collectOpen(c, open);
    }

    private Node build(Branch b, Set<String> open) {
        if (byId.containsKey(b.id())) return null; // ids are unique in the whole tree
        Node n = new Node(b.id(), b.label(), false);
        n.count = b.count();
        n.expanded = open.contains(b.id());
        byId.put(n.id, n);
        for (Branch c : b.children()) {
            Node child = build(c, open);
            if (child != null) n.children.add(child);
        }
        return n;
    }

    /** Sets the item count shown after a node's label; negative hides it. */
    public void count(String id, int count) {
        Node n = byId.get(id);
        if (n != null && n.count != count) {
            n.count = count;
            rebuild();
        }
    }

    /** Folds or unfolds a section, or expands or collapses a node. */
    public void toggle(String id) {
        Node n = byId.get(id);
        if (n == null) return;
        n.expanded = !n.expanded;
        rebuild();
    }

    public void expand(String id, boolean expanded) {
        Node n = byId.get(id);
        if (n != null && n.expanded != expanded) {
            n.expanded = expanded;
            rebuild();
        }
    }

    public boolean expanded(String id) {
        Node n = byId.get(id);
        return n != null && n.expanded;
    }

    public boolean has(String id) {
        return byId.containsKey(id);
    }

    /** Selects a node (not a section); an unknown id clears the selection. */
    public void select(String id) {
        Node n = byId.get(id);
        selected = n == null || n.section ? null : id;
    }

    public String selected() {
        return selected;
    }

    public List<Row> rows() {
        return rows;
    }

    /** The row index of a node, or -1 when it isn't drawn (inside a folded section or collapsed node). */
    public int rowOf(String id) {
        for (int i = 0; i < rows.size(); i++) if (rows.get(i).id().equals(id)) return i;
        return -1;
    }

    private void forget(Node n) {
        byId.remove(n.id);
        for (Node c : n.children) forget(c);
        if (n.id.equals(selected)) selected = null;
    }

    private void rebuild() {
        rows.clear();
        for (Node s : sections) {
            rows.add(new Row(s.id, s.label, -1, true, true, s.expanded, -1));
            if (s.expanded) for (Node n : s.children) add(n, 0);
        }
    }

    private void add(Node n, int depth) {
        boolean expandable = !n.children.isEmpty() || n.mayHaveChildren;
        rows.add(new Row(n.id, n.label, depth, false, expandable, n.expanded, n.count));
        if (n.expanded) for (Node c : n.children) add(c, depth + 1);
    }
}
