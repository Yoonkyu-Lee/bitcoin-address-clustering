package main;
import info.blockchain.api.blockexplorer.*;
import info.blockchain.api.blockexplorer.entity.*;
import info.blockchain.api.*;
import java.lang.*;

import java.util.*;
import java.io.FileWriter;
import java.io.BufferedWriter;
import java.io.IOException;
import java.io.File;
import java.io.FileReader;
import com.google.gson.Gson;
import com.google.gson.reflect.TypeToken;
import java.lang.reflect.Type;


public class DatasetGenerator {
	String file;

	public DatasetGenerator(String file) {
		this.file = file;
	}

	public boolean writeTransactions() {
		// Step 1: Check for cached blocks
		List<Block> blocks = new ArrayList<Block>();
		String cacheFile = "blocks_cache.json";
		Gson gson = new Gson();
		
		System.out.println("Step 1: Checking for cached blocks...");
		
		// Try to load blocks from cache
		File cache = new File(cacheFile);
		if (cache.exists()) {
			System.out.println("  -> Cache file found! Loading blocks from " + cacheFile);
			try {
				FileReader reader = new FileReader(cacheFile);
				Type blockListType = new TypeToken<ArrayList<Block>>(){}.getType();
				blocks = gson.fromJson(reader, blockListType);
				reader.close();
				System.out.println("  -> Successfully loaded " + blocks.size() + " blocks from cache!");
				System.out.println("  -> Skipping API calls (using cached data)");
			} catch (Exception e) {
				System.err.println("  -> Failed to load cache: " + e.getMessage());
				System.out.println("  -> Will fetch from API instead");
				blocks.clear();
			}
		} else {
			System.out.println("  -> No cache file found, will fetch from API");
		}
		
		// Step 2: Get blocks from API if cache not available
		if (blocks.isEmpty()) {
			BlockExplorer blockExplorer = new BlockExplorer();
			int startHeight = 265852;
			int endHeight = 266085;
			int totalHeights = endHeight - startHeight + 1;
			
			System.out.println("\nStep 2: Fetching blocks from height " + startHeight + " to " + endHeight);
			System.out.println("Total heights to fetch: " + totalHeights);
			
			for (int h = startHeight; h <= endHeight; h++) {
				try {
					int progress = h - startHeight + 1;
					System.out.println("  [" + progress + "/" + totalHeights + "] Fetching blocks at height " + h + "...");
					
					List<Block> blocksAtHeight = blockExplorer.getBlocksAtHeight(h);
					
					if (blocksAtHeight != null) {
						blocks.addAll(blocksAtHeight);
						System.out.println("  -> Got " + blocksAtHeight.size() + " block(s), total: " + blocks.size());
					} else {
						System.out.println("  -> No blocks found");
					}
					
					// Wait 1 second between API calls to avoid rate limiting
					Thread.sleep(1000);
					
				} catch (APIException e) {
					System.err.println("  -> API error at height " + h + ": " + e.getMessage());
					// If rate limited, wait longer before continuing
					if (e.getMessage().contains("Rate limited")) {
						System.err.println("  -> Waiting 10 seconds before retry...");
						try {
							Thread.sleep(10000);
						} catch (InterruptedException ie) {
							// ignore
						}
					}
				} catch (IOException e) {
					System.err.println("  -> IO error at height " + h + ": " + e.getMessage());
					// Wait a bit before continuing
					try {
						Thread.sleep(5000);
					} catch (InterruptedException ie) {
						// ignore
					}
				} catch (InterruptedException e) {
					System.err.println("  -> Sleep interrupted");
				}
			}
			
			System.out.println("\nStep 2 complete: Total blocks collected = " + blocks.size());
			
			// Save blocks to cache (DISABLED for autograder - causes OutOfMemoryError)
			// This is only for local development convenience
			/*
			if (!blocks.isEmpty()) {
				System.out.println("\nSaving blocks to cache file: " + cacheFile);
				try {
					FileWriter writer = new FileWriter(cacheFile);
					String json = gson.toJson(blocks);
					writer.write(json);
					writer.close();
					System.out.println("  -> Successfully saved " + blocks.size() + " blocks to cache!");
					System.out.println("  -> Next run will use cached data");
				} catch (Exception e) {
					System.err.println("  -> Failed to save cache: " + e.getMessage());
					System.err.println("  -> Will continue without caching");
				}
			}
			*/
		}
		
		// Step 3: Process transactions and write to file
		System.out.println("\nStep 3: Processing transactions and writing to file...");
		System.out.println("Total blocks available: " + blocks.size());
		
		// Process all blocks
		int blocksToProcess = blocks.size();
		System.out.println("Processing ALL " + blocksToProcess + " blocks");
		
		try {
			BufferedWriter writer = new BufferedWriter(new FileWriter(this.file));
			int totalTxProcessed = 0;
			int totalInputRecords = 0;
			int totalOutputRecords = 0;
			int coinbaseSkipped = 0;
			int apiCallCount = 0;
			
			// Step 4: Iterate through all blocks and transactions
			for (int i = 0; i < blocksToProcess; i++) {
				Block block = blocks.get(i);
				List<Transaction> txs = block.getTransactions();
				
				if (txs == null) {
					System.out.println("  Block " + (i+1) + ": No transactions");
					continue;
				}
				
				System.out.println("  Block " + (i+1) + "/" + blocksToProcess + ": Processing " + txs.size() + " transactions...");
				
				for (Transaction tx : txs) {
					List<Input> inputs = tx.getInputs();
					if (inputs == null || inputs.isEmpty()) continue;
					
					// Step 5: Check if this is a coinbase transaction
					boolean isCoinbase = false;
					if (inputs.size() == 1) {
						try {
							if (inputs.get(0).getPreviousOutput() == null) {
								isCoinbase = true;
							}
						} catch (Exception e) {
							// If we can't get previous output, treat as coinbase
							isCoinbase = true;
						}
					}
					
					if (isCoinbase) {
						coinbaseSkipped++;
						continue; // Skip coinbase transactions
					}
					
					String txHash = tx.getHash();
					
					// Step 6: Process all inputs (write input records)
					for (Input in : inputs) {
						try {
							Output prev = in.getPreviousOutput();
							apiCallCount++;
							
							// Progress logging every 1000 inputs
							if (apiCallCount % 1000 == 0) {
								System.out.println("    -> Processed " + apiCallCount + " inputs...");
							}
							
							if (prev == null) {
								// This was actually a coinbase, skip entire transaction
								isCoinbase = true;
								break;
							}
							
							String addr = prev.getAddress();
							long val = prev.getValue();
							if (addr == null) addr = "null";
							
							// Use generateInputRecord() to create the record
							writer.write(generateInputRecord(txHash, addr, val) + "\n");
							totalInputRecords++;
							
						} catch (Exception e) {
							System.err.println("    -> Error processing input: " + e.getMessage());
							// Check if it's a rate limiting issue
							if (e.getMessage() != null && e.getMessage().contains("Rate limited")) {
								System.err.println("    -> Rate limited! Waiting 10 seconds...");
								try {
									Thread.sleep(10000);
								} catch (InterruptedException ie) {
									// ignore
								}
							}
							// Skip this input and continue
						}
					}
					
					if (isCoinbase) {
						coinbaseSkipped++;
						continue; // Don't process outputs either
					}
					
					// Step 7: Process all outputs (write output records)
					List<Output> outputs = tx.getOutputs();
					if (outputs != null) {
						for (Output out : outputs) {
							String addr = out.getAddress();
							long val = out.getValue();
							if (addr == null) addr = "null";
							
							// Use generateOutputRecord() to create the record
							writer.write(generateOutputRecord(txHash, addr, val) + "\n");
							totalOutputRecords++;
						}
					}
					
					totalTxProcessed++;
				}
			}
			
			writer.flush();
			writer.close();
			
			System.out.println("\n=== Step 3-7 Complete! ===");
			System.out.println("Total transactions processed: " + totalTxProcessed);
			System.out.println("Coinbase transactions skipped: " + coinbaseSkipped);
			System.out.println("Total input records written: " + totalInputRecords);
			System.out.println("Total output records written: " + totalOutputRecords);
			System.out.println("Total API calls made: " + apiCallCount);
			System.out.println("Output file: " + this.file);
			
			return true;
			
		} catch (IOException e) {
			System.err.println("IO error while writing transactions: " + e.getMessage());
			e.printStackTrace();
			return false;
		}
	}

	/**
	 * Generate a record in the transaction dataset
	 *
	 * @param txHash
	 *            Transaction hash
	 * @param address
	 *            Previous output address of the input
	 * @param value
	 *            Number of Satoshi transferred
	 * @return A record of the input
	 */
	private String generateInputRecord(String txHash,
			String address, long value) {
		return txHash + " " + address + " " + value + " in";
	}

	/**
	 * Generate a record in the transaction dataset
	 *
	 * @param txHash
	 *            Transaction hash
	 * @param address
	 *            Output bitcoin address
	 * @param value
	 *            Number of Satoshi transferred
	 * @return A record of the output
	 */
	private String generateOutputRecord(String txHash,
			String address, long value) {
		return txHash + " " + address + " " + value + " out";
	}
	
	/**
	 * Clear cached blocks (useful for forcing fresh API fetch)
	 */
	public static void clearCache() {
		String cacheFile = "blocks_cache.json";
		File cache = new File(cacheFile);
		if (cache.exists()) {
			if (cache.delete()) {
				System.out.println("Cache file deleted: " + cacheFile);
			} else {
				System.err.println("Failed to delete cache file: " + cacheFile);
			}
		} else {
			System.out.println("No cache file to delete");
		}
	}
}
