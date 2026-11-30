package com.roamclear.engine;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.Reader;
import java.util.ArrayList;
import java.util.List;

/** Minimal CSV reader for the well-formed feeds RoamClear ingests (no embedded quotes). */
public final class Csv {
    private Csv() {}

    public static List<String[]> rows(Reader r) throws IOException {
        List<String[]> out = new ArrayList<>();
        try (BufferedReader br = new BufferedReader(r)) {
            String line = br.readLine(); // header
            while ((line = br.readLine()) != null) {
                line = line.trim();
                if (line.isEmpty()) continue;
                out.add(line.split(",", -1));
            }
        }
        return out;
    }

    public static List<Cdr> cdrs(Reader r) throws IOException {
        List<Cdr> out = new ArrayList<>();
        for (String[] c : rows(r)) {
            out.add(new Cdr(c[0], c[1], c[2], c[3], c[4], Cdr.Service.valueOf(c[5]), c[6],
                    Long.parseLong(c[7]), Long.parseLong(c[8]), c[9]));
        }
        return out;
    }
}
