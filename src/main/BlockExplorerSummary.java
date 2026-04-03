package main;
import info.blockchain.api.blockexplorer.*;
import info.blockchain.api.blockexplorer.entity.*;
import info.blockchain.api.*;
import java.lang.*;

import java.util.*;
import java.io.IOException;

public class BlockExplorerSummary {

	private static final String TARGET_BLOCK_HASH = "000000000000000f5795bfe1de0381a44d4d5ea2ad81c21d77f275bffa03e8b3";

	private final BlockExplorer blockExplorer;
	private final Block block;

	public BlockExplorerSummary() {
		BlockExplorer explorer = new BlockExplorer();
		Block fetchedBlock = null;
		try {
			fetchedBlock = explorer.getBlock(TARGET_BLOCK_HASH);
		} catch (APIException | IOException e) {
			throw new RuntimeException("Failed to fetch target block", e);
		}
		this.blockExplorer = explorer;
		this.block = fetchedBlock;
	}

	/**
	 * @return size of the block
	 */
	public long getBlockSize() {
		return block.getSize();
	}

	/**
	 * @return hash of the previous block
	 */
	public String getPrevHash() {
		return block.getPreviousBlockHash();
	}

	/**
	 * @return number of transactions in current block
	 */
	public int getTxCount() {
		List<Transaction> txs = block.getTransactions();
		return txs == null ? 0 : txs.size();
	}

	/**
	 * @return list of output addresses
	 */
	public List<String> getOutputAddresses() {
		List<Transaction> txs = block.getTransactions();
		if (txs == null || txs.isEmpty()) return Collections.emptyList();

		Transaction best = null;
		int maxOutputs = -1;
		for (Transaction tx : txs) {
			List<Output> outputs = tx.getOutputs();
			int count = outputs == null ? 0 : outputs.size();
			if (count > maxOutputs) {
				maxOutputs = count;
				best = tx;
			}
		}

		if (best == null) return Collections.emptyList();

		List<String> result = new ArrayList<>();
		for (Output out : best.getOutputs()) {
			String addr = out.getAddress();
			if (addr != null) {
				result.add(addr);
			}
		}
		return result;
	}

	/**
	 * @return list of input addresses
	 */
	public List<String> getInputAddresses() {
		List<Transaction> txs = block.getTransactions();
		if (txs == null || txs.isEmpty()) return Collections.emptyList();

		Transaction best = null;
		int maxInputs = -1;
		for (Transaction tx : txs) {
			List<Input> inputs = tx.getInputs();
			int count = inputs == null ? 0 : inputs.size();
			if (count > maxInputs) {
				maxInputs = count;
				best = tx;
			}
		}

		if (best == null) return Collections.emptyList();

		List<String> result = new ArrayList<>();
		for (Input in : best.getInputs()) {
			Output prev = null;
			try {
				prev = in.getPreviousOutput();
			} catch (Exception e) {
				prev = null;
			}
			if (prev != null) {
				String addr = prev.getAddress();
				if (addr != null) result.add(addr);
			}
		}
		return result;
	}

	/**
	 * @return the bitcoin address that has received the largest amount of Satoshi
	 */
	public String getLargestRcv() {
		List<Transaction> txs = block.getTransactions();
		if (txs == null || txs.isEmpty()) return null;

		long maxValue = Long.MIN_VALUE;
		String maxAddr = null;
		for (Transaction tx : txs) {
			for (Output out : tx.getOutputs()) {
				long v = out.getValue();
				if (v > maxValue) {
					maxValue = v;
					maxAddr = out.getAddress();
				}
			}
		}
		return maxAddr;
	}

	/**
	 * Coinbase transactions are detected by checking whether the summed previous-output value is zero.
	 * This is more reliable here than assuming a null previous output from the library wrapper.
	 *
	 * @return number of coin base transactions
	 */
	public int getCoinbaseCount() {
		List<Transaction> txs = block.getTransactions();
		if (txs == null || txs.isEmpty()) return 0;

		int count = 0;
		for (Transaction tx : txs) {
			long inputSum = 0L;
			for (Input in : tx.getInputs()) {
				Output prev = null;
				try {
					prev = in.getPreviousOutput();
				} catch (Exception e) {
					prev = null;
				}
				if (prev != null) inputSum += prev.getValue();
			}
			if (inputSum == 0L) count++;
		}
		return count;
	}

	/**
	 * @return number of Satoshi generated
	 */
	public long getSatoshiGen() {
		List<Transaction> txs = block.getTransactions();
		if (txs == null || txs.isEmpty()) return 0L;

		long generated = 0L;
		for (Transaction tx : txs) {
			long inputSum = 0L;
			for (Input in : tx.getInputs()) {
				Output prev = null;
				try {
					prev = in.getPreviousOutput();
				} catch (Exception e) {
					prev = null;
				}
				if (prev != null) inputSum += prev.getValue();
			}
			if (inputSum == 0L) {
				for (Output out : tx.getOutputs()) {
					generated += out.getValue();
				}
			}
		}
		return generated;
	}

}
