package main;

import java.io.BufferedReader;
import java.io.BufferedWriter;
import java.io.FileReader;
import java.io.FileWriter;
import java.io.IOException;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.io.FileNotFoundException;
import java.util.ArrayList;
import java.io.FileInputStream;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.lang.Math;

public class UserCluster {
	private Map<Long, List<String>> userMap; // Map a user id to a list of
												// bitcoin addresses
	private Map<String, Long> keyMap; // Map a bitcoin address to a user id

	int hash_index = 0;
	int addr_index = 1;
	int val_index  = 2;
	int type_index = 3;
	int column_len = 4;

	public UserCluster() {
		userMap = new HashMap<Long, List<String>>();
		keyMap = new HashMap<String, Long>();
	}

	/**
	 * Read transactions from file
	 *
	 * @param file
	 * @return true if read succeeds; false otherwise
	 */
	public boolean readTransactions(String file) {
        // We will read the dataset and initialize keyMap/userMap entries for all addresses
        // without clustering yet. Each address gets a provisional unique user id initially.
        long nextUserId = 1L;
        try {
            BufferedReader r = new BufferedReader(new FileReader(file));
            String line;
            while ((line = r.readLine()) != null) {
                String[] s = line.split(" ");
                if (s.length < column_len) {
                    System.err.println("Invalid format: " + line);
                    r.close();
                    return false;
                }
                String address = s[addr_index];
                if (!keyMap.containsKey(address)) {
                    keyMap.put(address, nextUserId);
                    List<String> list = new ArrayList<String>();
                    list.add(address);
                    userMap.put(nextUserId, list);
                    nextUserId++;
                }
            }
            r.close();
            return true;
        } catch (FileNotFoundException e) {
            System.err.println("Transactions file not found: " + file);
        } catch (IOException e) {
            e.printStackTrace();
        }
        return false;
	}

	/**
	 * Merge addresses based on joint control
	 */
	public void mergeAddresses() {
        // Union-Find over addresses appearing as inputs of the same transaction
        // Build lists of input addresses per txHash
        Map<String, List<String>> txToInputAddresses = new HashMap<String, List<String>>();
        try {
            BufferedReader r = new BufferedReader(new FileReader("transactions.txt"));
            String line;
            while ((line = r.readLine()) != null) {
                String[] s = line.split(" ");
                if (s.length < column_len) continue;
                if ("in".equals(s[type_index])) {
                    String tx = s[hash_index];
                    String addr = s[addr_index];
                    List<String> list = txToInputAddresses.get(tx);
                    if (list == null) {
                        list = new ArrayList<String>();
                        txToInputAddresses.put(tx, list);
                    }
                    list.add(addr);
                }
            }
            r.close();
        } catch (IOException e) {
            e.printStackTrace();
            return;
        }

        // Disjoint set maps address -> parent address
        Map<String, String> parent = new HashMap<String, String>();
        for (String addr : keyMap.keySet()) parent.put(addr, addr);

        java.util.function.Function<String, String> find = new java.util.function.Function<String, String>() {
            public String apply(String x) {
                String p = parent.get(x);
                if (p == null) { parent.put(x, x); return x; }
                if (!p.equals(x)) {
                    String root = this.apply(p);
                    parent.put(x, root);
                    return root;
                }
                return x;
            }
        };
        java.util.function.BiConsumer<String, String> union = new java.util.function.BiConsumer<String, String>() {
            public void accept(String a, String b) {
                String ra = find.apply(a);
                String rb = find.apply(b);
                if (!ra.equals(rb)) parent.put(ra, rb);
            }
        };

        // Union all input addresses per transaction
        for (List<String> inputs : txToInputAddresses.values()) {
            if (inputs.size() <= 1) continue;
            String first = inputs.get(0);
            for (int i = 1; i < inputs.size(); i++) {
                union.accept(first, inputs.get(i));
            }
        }

        // Rebuild userMap/keyMap from unions
        userMap.clear();
        Map<String, Long> rootToUserId = new HashMap<String, Long>();
        long nextUserId = 1L;
        for (String addr : keyMap.keySet()) {
            String root = find.apply(addr);
            Long uid = rootToUserId.get(root);
            if (uid == null) {
                uid = nextUserId++;
                rootToUserId.put(root, uid);
                userMap.put(uid, new ArrayList<String>());
            }
            userMap.get(uid).add(addr);
            keyMap.put(addr, uid);
        }
	}

	/**
	 * Return number of users (i.e., clusters) in the transaction dataset
	 *
	 * @return number of users (i.e., clusters)
	 */
	public int getUserNumber() {
        return userMap.size();
	}

	/**
	 * Return the largest cluster size
	 *
	 * @return size of the largest cluster
	 */
	public int getLargestClusterSize() {
        int max = 0;
        for (List<String> list : userMap.values()) {
            if (list != null && list.size() > max) max = list.size();
        }
        return max;
	}

	public boolean writeUserMap(String file) {
		try {
			BufferedWriter w = new BufferedWriter(new FileWriter(file));
			for (long user : userMap.keySet()) {
				List<String> keys = userMap.get(user);
				w.write(user + " ");
				for (String k : keys) {
					w.write(k + " ");
				}
				w.newLine();
			}
			w.flush();
			w.close();
		} catch (IOException e) {
			System.err.println("Error in writing user list!");
			e.printStackTrace();
			return false;
		}

		return true;
	}

	public boolean writeKeyMap(String file) {
		try {
			BufferedWriter w = new BufferedWriter(new FileWriter(file));
			for (String key : keyMap.keySet()) {
				w.write(key + " " + keyMap.get(key) + "\n");
				w.newLine();
			}
			w.flush();
			w.close();
		} catch (IOException e) {
			System.err.println("Error in writing key map!");
			e.printStackTrace();
			return false;
		}

		return true;
	}

	public boolean writeUserGraph(String txFile, String userGraphFile) {
	     try {
                        BufferedReader r1 = new BufferedReader(new FileReader(txFile));
                        Map<String, Long> txUserMap = new HashMap<String, Long>();
                        String nextLine;
                        while ((nextLine = r1.readLine()) != null) {
                                String[] s = nextLine.split(" ");
                                if (s.length < column_len) {
                                        System.err.println("Invalid format: " + nextLine);
                                        r1.close();
                                        return false;
                                }
                                if (s[type_index].equals("in") && !txUserMap.containsKey(s[hash_index])) { // new transaction
                                        Long user;
                                        if ((user=keyMap.get(s[addr_index])) == null) {
                                                System.err.println(s[addr_index] + " is not in the key map!");
                                                System.out.println(nextLine);
                                                r1.close();
                                                return false;
                                        }
                                        txUserMap.put(s[hash_index], user);
                                }
                        }
                        r1.close();

                        BufferedReader r2 = new BufferedReader(new FileReader(txFile));
                        BufferedWriter w = new BufferedWriter(new FileWriter(userGraphFile));
                        while ((nextLine = r2.readLine()) != null) {
                                String[] s = nextLine.split(" ");
                                if (s.length < column_len) {
                                        System.err.println("Invalid format: " + nextLine);
                                        r2.close();
                                        w.flush();
                                        w.close();
                                        return false;
                                }
                                if (s[type_index].equals("out")) {
                                        if(txUserMap.get(s[hash_index]) == null) {
                                                System.err.println("Did not find input transaction for Tx: " + s[hash_index]);
                                                r2.close();
                                                w.flush();
                                                w.close();
                                                return false;
                                        }
                                        long inputUser = txUserMap.get(s[hash_index]);
                                        Long outputUser;
                                        if ((outputUser=keyMap.get(s[addr_index])) == null) {
                                                System.err.println(s[addr_index] + " is not in the key map!");
                                                r2.close();
                                                w.flush();
                                                w.close();
                                                return false;
                                        }
                                        w.write(inputUser + "," + outputUser + "," + s[val_index] + "\n");
                                }
                        }
                        r2.close();
                        w.flush();
                        w.close();
                } catch (IOException e) {
                        e.printStackTrace();
                }
                return true;

	}

}
