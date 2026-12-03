package io.github.trysac.build_vs_buy_decision;

import java.util.List;

/** Result of one analysis, ready to be rendered. */
record Analysis(
    String command,
    Model.Doc doc,
    int years,
    List<Tco.OptionTco> tco,
    List<String> ranking,
    List<Rules.Finding> findings,
    List<Tco.Scenario> sensitivity,
    boolean robust) {}
