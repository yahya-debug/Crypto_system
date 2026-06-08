package project1;

import java.io.File;
import java.io.FileNotFoundException;
import java.io.PrintWriter;
import java.util.Scanner;

public class FileOperatoins {
	public static String read(String file) {
		try (Scanner file_scan = new Scanner(new File(file))) {
			StringBuilder sb = new StringBuilder();
			while (file_scan.hasNext())
				sb.append(file_scan.nextLine());
			return sb.toString();
		} catch (FileNotFoundException e) {
			System.out.println(e.getMessage());
		}
		return "";
	}
	public static void write(String str, String file) {
		try (PrintWriter file_writer = new PrintWriter(new File(file))) {
			file_writer.println(str);
		} catch (FileNotFoundException e) {
			System.out.println(e.getMessage());
		}
	}
}
