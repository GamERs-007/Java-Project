package com.bombcat.simulation;

public final class SimulationMain {
    private SimulationMain() {}

    public static void main(String[] args) {
        if (args.length > 2) throw new IllegalArgumentException("Usage: [games] [seed]");
        int games = args.length > 0 ? Integer.parseInt(args[0]) : 10000;
        long seed = args.length > 1 ? Long.parseLong(args[1]) : 20260914L;
        System.out.print(new Simulator().run(games, seed).format());
    }
}
