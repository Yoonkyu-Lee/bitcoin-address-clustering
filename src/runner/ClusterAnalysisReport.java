package runner;

import java.io.BufferedWriter;
import java.io.FileWriter;
import java.io.IOException;

import main.UserCluster;

public class ClusterAnalysisReport {
	public static void main(String[] args) {
		UserCluster uc = new UserCluster();
		uc.readTransactions("transactions.txt");
		uc.mergeAddresses();
		if (!uc.writeKeyMap("keyMap.txt")) {
			System.err.println("Cannot write to keyMap.txt!");
		}
		if (!uc.writeUserMap("userMap.txt")) {
			System.err.println("Cannot write to userMap.txt!");
		}
		try {
			BufferedWriter w = new BufferedWriter(new FileWriter("cluster_summary.txt"));
			w.write("1. " + uc.getUserNumber() + "\n");
			w.write("2. " + uc.getLargestClusterSize() + "\n");
			w.flush();
			w.close();
		} catch (IOException e) {
			System.err.println("Cannot write to cluster_summary.txt!");
			e.printStackTrace();
		}

		if (!uc.writeUserGraph("transactions.txt", "userGraph.txt")) {
			System.err.println("Cannot write user graph!");
		}
	}
}
