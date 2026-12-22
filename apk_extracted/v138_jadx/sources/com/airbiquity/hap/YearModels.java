package com.airbiquity.hap;

import java.util.LinkedList;

/* loaded from: classes.dex */
public class YearModels {
    public final LinkedList<String> models;
    public final int year;

    public YearModels(int i, LinkedList<String> linkedList) {
        this.year = i;
        this.models = linkedList;
    }

    public String toString() {
        return "" + this.year;
    }
}
