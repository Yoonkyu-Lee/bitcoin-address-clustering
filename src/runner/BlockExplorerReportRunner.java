package runner;

import java.io.BufferedWriter;
import java.io.FileWriter;
import java.io.IOException;
import java.util.Arrays;
import java.util.List;

import main.BlockExplorerSummary;

public class BlockExplorerReportRunner {
	public static void main(String[] args) {
		BlockExplorerSummary summary = new BlockExplorerSummary();

		try {
			BufferedWriter w = new BufferedWriter(new FileWriter("block_lookup_summary.txt"));
			w.write("3.1.2\n");
			w.write("1." + summary.getBlockSize() + "\n");
			w.write("2." + summary.getPrevHash() + "\n");
			w.write("3." + summary.getTxCount() + "\n");
			w.newLine();
			w.write("3.1.3\n");
			w.write("1.\n");
			List<String> outAddr = summary.getOutputAddresses();
			String[] outArray = new String[outAddr.size()];
			outAddr.toArray(outArray);
			Arrays.sort(outArray);
			for (String s : outArray) {
				w.write(s + "\n");
			}
			w.write("2.\n");
			List<String> inAddr = summary.getInputAddresses();
			String[] inArray = new String[inAddr.size()];
			inAddr.toArray(inArray);
			Arrays.sort(inArray);
			for (String s : inArray) {
				w.write(s + "\n");
			}
			w.write("3." + summary.getLargestRcv() + "\n");
			w.write("4." + summary.getCoinbaseCount() + "\n");
			w.write("5." + summary.getSatoshiGen() + "\n");
			w.flush();
			w.close();
		} catch (IOException e) {
			e.printStackTrace();
		}
	}
}
