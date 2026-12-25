package rs.praksa.grafik.GUI;

import java.awt.Color;
import java.awt.Font;
import java.awt.Graphics2D;
import java.awt.Insets;
import java.awt.RenderingHints;
import java.awt.event.*;
import java.awt.geom.Rectangle2D;
import java.awt.image.BufferedImage;
import java.io.*;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.text.ParseException;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Date;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.StringJoiner;

import javax.imageio.ImageIO;
import javax.swing.*;
import javax.swing.event.ChangeEvent;
import javax.swing.event.ChangeListener;

import rs.praksa.grafik.controller.CanvasController;
import rs.praksa.grafik.controller.MainController;
import rs.praksa.grafik.core.ApplicationFramework;
import rs.praksa.grafik.model.Drawing;
import rs.praksa.grafik.model.Element;
import rs.praksa.grafik.model.Group;
import rs.praksa.grafik.model.ShapeElement;

/**
 * gRAFik
 *
 * @author praksa
 * @version 0.3
 */
public class Main extends JFrame implements CanvasController.View {

	private static final long serialVersionUID = 1L;

	// Keep the existing filenames and column order for the text database.
	private static final File DATABASE_DIRECTORY = new File("baza");
	private static final File DRAWING_INDEX_FILE = new File(DATABASE_DIRECTORY, "crtezi.txt");
	private static final File DRAWING_ELEMENTS_FILE = new File(DATABASE_DIRECTORY, "elementi.txt");
	private static final String DATE_FORMAT = "dd.MM.yyyy HH:mm";
	private static final String NO_GROUP = "0";
	private static final String NO_VALUE = "-";

	private static final String BACKUP_FILE_NAME = "backup.dat";
	private static final int UNSAVED_DRAWING_ID = -1;
	private static final String UNTITLED_DRAWING_NAME = "Untitled";

	private static Main instance;

	private final CanvasController canvasController;
	private final MainController mainController;
	private final DrawingPanel canvas;
	private final JTextField coordinatesField = new JTextField();
	private final JLabel zoomStatusLabel = new JLabel("Zoom: 1.0");
	private final JTextField zoomField = new JTextField("1.0");
	private final JLabel modeStatusLabel = new JLabel("Selection");
	private final JComboBox<String> modeSelector;
	private final JSpinner strokeWidthSpinner;
	private final JSpinner rotationSpinner;
	private final JSpinner widthSpinner;
	private final JSpinner heightSpinner;
	private final JCheckBox keepAspectRatioCheckBox;
	private final JCheckBox noFillCheckBox;
	private JButton fillColorButton;

	private boolean updatingProperties;

	public static Main getInstance() {
		if (instance == null) {
			instance = new Main();
		}
		return instance;
	}

	private Main() {
		super("gRAFik");
		setDefaultCloseOperation(JFrame.DO_NOTHING_ON_CLOSE);
		setSize(1000, 700);
		setResizable(false);
		setLocationRelativeTo(null);
		getContentPane().setLayout(null);
		getContentPane().setBackground(new Color(204, 204, 255));

		canvasController = new CanvasController(Main::getCurrentDrawing, this);
		mainController = new MainController(this, canvasController);
		canvas = new DrawingPanel(canvasController);
		canvas.setBounds(5, 5, 760, 590);
		getContentPane().add(canvas);

		JLabel modeLabel = new JLabel("Mode:");
		modeLabel.setBounds(780, 5, 40, 22);
		getContentPane().add(modeLabel);
		// The item indices match the canvas mode constants.
		modeSelector = new JComboBox<>(new String[] { "0 - Selection", "1 - Rectangle", "2 - Ellipse", "3 - Line",
				"4 - Polygon", "5 - Pan" });
		modeSelector.setBounds(820, 5, 160, 22);
		modeSelector.setActionCommand(MainController.CHANGE_MODE);
		modeSelector.addActionListener(mainController);
		getContentPane().add(modeSelector);

		initializeButtons();

		JLabel strokeWidthLabel = new JLabel("Stroke:");
		strokeWidthLabel.setBounds(780, 65, 40, 22);
		getContentPane().add(strokeWidthLabel);
		strokeWidthSpinner = new JSpinner(new SpinnerNumberModel(2, 1, 20, 1));
		strokeWidthSpinner.setBounds(820, 65, 60, 22);
		strokeWidthSpinner.addChangeListener(new ChangeListener() {
			public void stateChanged(ChangeEvent event) {
				mainController.setStrokeWidth((Integer) strokeWidthSpinner.getValue());
				refresh();
			}
		});
		getContentPane().add(strokeWidthSpinner);

		JLabel zoomLabel = new JLabel("Zoom:");
		zoomLabel.setBounds(780, 125, 45, 22);
		getContentPane().add(zoomLabel);
		zoomField.setBounds(830, 125, 60, 22);
		getContentPane().add(zoomField);

		// Status bar
		coordinatesField.setEditable(false);
		coordinatesField.setBounds(5, 600, 400, 25);
		getContentPane().add(coordinatesField);
		zoomStatusLabel.setBounds(420, 600, 200, 25);
		getContentPane().add(zoomStatusLabel);
		modeStatusLabel.setBounds(630, 600, 140, 25);
		getContentPane().add(modeStatusLabel);

		// Shape properties
		JLabel rotationLabel = new JLabel("Angle:");
		rotationLabel.setBounds(780, 440, 40, 22);
		getContentPane().add(rotationLabel);
		rotationSpinner = new JSpinner(new SpinnerNumberModel(0, 0, 359, 1));
		rotationSpinner.setBounds(820, 440, 60, 22);
		rotationSpinner.addChangeListener(new ChangeListener() {
			public void stateChanged(ChangeEvent event) {
				if (updatingProperties) {
					return;
				}
				mainController.setShapeRotationDegrees((Integer) rotationSpinner.getValue());
				refresh();
			}
		});
		getContentPane().add(rotationSpinner);
		JLabel widthLabel = new JLabel("W:");
		widthLabel.setBounds(780, 470, 30, 22);
		getContentPane().add(widthLabel);
		widthSpinner = new JSpinner(new SpinnerNumberModel(100, 1, 5000, 1));
		widthSpinner.setBounds(808, 470, 62, 22);
		getContentPane().add(widthSpinner);
		JLabel heightLabel = new JLabel("H:");
		heightLabel.setBounds(885, 470, 30, 22);
		getContentPane().add(heightLabel);
		heightSpinner = new JSpinner(new SpinnerNumberModel(100, 1, 5000, 1));
		heightSpinner.setBounds(913, 470, 62, 22);
		getContentPane().add(heightSpinner);
		keepAspectRatioCheckBox = new JCheckBox("Keep ratio");
		keepAspectRatioCheckBox.setBounds(780, 497, 100, 22);
		keepAspectRatioCheckBox.setOpaque(false);
		getContentPane().add(keepAspectRatioCheckBox);
		noFillCheckBox = new JCheckBox("No fill");
		noFillCheckBox.setBounds(885, 497, 95, 22);
		noFillCheckBox.setOpaque(false);
		noFillCheckBox.addActionListener(new ActionListener() {
			public void actionPerformed(ActionEvent event) {
				fillColorButton.setEnabled(!noFillCheckBox.isSelected());
				if (noFillCheckBox.isSelected()) {
					mainController.clearFillColor();
				}
				refresh();
			}
		});
		getContentPane().add(noFillCheckBox);
		widthSpinner.addChangeListener(new ChangeListener() {
			public void stateChanged(ChangeEvent event) {
				if (updatingProperties) {
					return;
				}
				Element selectedElement = canvasController.getSelectedElement();
				if (!(selectedElement instanceof ShapeElement)) {
					return;
				}
				Rectangle2D bounds = selectedElement.getBounds();
				int width = (Integer) widthSpinner.getValue();
				int height = (Integer) heightSpinner.getValue();
				if (keepAspectRatioCheckBox.isSelected() && bounds.getWidth() > 0) {
					height = (int) Math.round(width * bounds.getHeight() / bounds.getWidth());
					updatingProperties = true;
					heightSpinner.setValue(Math.max(height, 1));
					updatingProperties = false;
				}
				mainController.resizeSelectedShape(bounds, new Rectangle2D.Double(bounds.getX(), bounds.getY(), width, Math.max(height, 1)));
				refresh();
			}
		});
		heightSpinner.addChangeListener(new ChangeListener() {
			public void stateChanged(ChangeEvent event) {
				if (updatingProperties) {
					return;
				}
				Element selectedElement = canvasController.getSelectedElement();
				if (!(selectedElement instanceof ShapeElement)) {
					return;
				}
				Rectangle2D bounds = selectedElement.getBounds();
				int width = (Integer) widthSpinner.getValue();
				int height = (Integer) heightSpinner.getValue();
				if (keepAspectRatioCheckBox.isSelected() && bounds.getHeight() > 0) {
					width = (int) Math.round(height * bounds.getWidth() / bounds.getHeight());
					updatingProperties = true;
					widthSpinner.setValue(Math.max(width, 1));
					updatingProperties = false;
				}
				mainController.resizeSelectedShape(bounds, new Rectangle2D.Double(bounds.getX(), bounds.getY(), Math.max(width, 1), height));
				refresh();
			}
		});

		// Back up unsaved changes every minute.
		new javax.swing.Timer(60000, new ActionListener() {
			public void actionPerformed(ActionEvent event) {
				if (getCurrentDrawing().isDirty()) {
					writeAutomaticBackup();
				}
			}
		}).start();

		addWindowListener(new WindowAdapter() {
			@Override
			public void windowClosing(WindowEvent event) {
				closeApplication();
			}
		});

		observeDrawing(getCurrentDrawing());
		refreshProperties();
		refresh();
	}

	static Drawing getCurrentDrawing() {
		return ApplicationFramework.getInstance().getDrawing();
	}

	// Keep the window in sync with changes to the active drawing.
	private void observeDrawing(Drawing drawing) {
		drawing.addListener(changedDrawing -> {
			if (changedDrawing == getCurrentDrawing()) {
				changedDrawing.setDirty(true);
				refresh();
			}
		});
	}

	private void replaceDrawing(Drawing drawing, int drawingId, String name, boolean hasUnsavedChanges) {
		ApplicationFramework.getInstance().setDrawing(drawing);
		observeDrawing(drawing);
		canvasController.clearSelection();
		drawing.setId(drawingId);
		drawing.setName(name);
		drawing.setDirty(hasUnsavedChanges);
	}

	private void initializeButtons() {
		addButton("Stroke color", MainController.CHOOSE_STROKE_COLOR, 780, 35, 95, 25);
		fillColorButton = addButton("Fill color", MainController.CHOOSE_FILL_COLOR, 885, 35, 95, 25);

		addButton("+", MainController.ZOOM_IN, 780, 95, 45, 25);
		addButton("-", MainController.ZOOM_OUT, 830, 95, 45, 25);
		addButton("1:1", MainController.RESET_ZOOM, 880, 95, 50, 25);
		addButton("OK", MainController.APPLY_ZOOM, 895, 125, 50, 22);

		JButton newDrawingButton = addButton("New drawing", MainController.NEW_DRAWING, 780, 160, 200, 30);
		newDrawingButton.setFont(new Font("Arial", Font.BOLD, 16));
		addButton("Open", MainController.OPEN_DRAWING, 780, 195, 95, 25);
		addButton("Save", MainController.SAVE_DRAWING, 885, 195, 95, 25);
		addButton("Save as...", MainController.SAVE_DRAWING_AS, 780, 225, 200, 25);

		JButton deleteSelectionButton = addButton("Delete selection", MainController.DELETE_SELECTION, 780, 260, 200, 40);
		deleteSelectionButton.setBackground(Color.RED);
		deleteSelectionButton.setForeground(Color.WHITE);

		addButton("Group", MainController.GROUP_SELECTION, 780, 305, 95, 25);
		addButton("Ungroup", MainController.UNGROUP_SELECTION, 885, 305, 95, 25);

		JButton backupButton = addButton("Backup", MainController.CREATE_BACKUP, 780, 345, 95, 25);
		backupButton.setBackground(Color.YELLOW);
		addButton("Restore", MainController.RESTORE_BACKUP, 885, 345, 95, 25);
		addButton("PNG", MainController.EXPORT_PNG, 780, 380, 60, 25);
		addButton("Rot. L", MainController.ROTATE_LEFT, 850, 380, 60, 25);
		addButton("Rot. R", MainController.ROTATE_RIGHT, 920, 380, 60, 25);
		addButton("Export JSON", MainController.EXPORT_JSON, 780, 410, 95, 25);
		addButton("Import JSON", MainController.IMPORT_JSON, 885, 410, 95, 25);
		addButton("Fit", MainController.FIT_DRAWING, 885, 440, 95, 22);
		addButton("Cancel", MainController.CANCEL, 780, 525, 95, 25);
		addButton("Delete saved", MainController.DELETE_SAVED_DRAWING, 885, 525, 95, 25);

		JButton aboutButton = addButton("?", MainController.ABOUT, 780, 560, 40, 30);
		aboutButton.setFont(new Font("Comic Sans MS", Font.BOLD, 14));
		JButton exitButton = addButton("Exit", MainController.CLOSE_APPLICATION, 880, 560, 100, 30);
		exitButton.setBackground(Color.RED);
	}

	private JButton addButton(String label, String command, int x, int y, int width, int height) {
		JButton button = new JButton(label);
		button.setMargin(new Insets(2, 5, 2, 5));
		button.setActionCommand(command);
		button.setBounds(x, y, width, height);
		button.addActionListener(mainController);
		getContentPane().add(button);
		return button;
	}

	@Override
	public void refresh() {
		setTitle("gRAFik - " + getCurrentDrawing().getName()
				+ (getCurrentDrawing().isDirty() ? " *" : ""));
		double zoom = canvasController.getZoom();
		zoomStatusLabel.setText("Zoom: " + zoom);
		zoomField.setText(Double.toString(zoom));
		showMode(canvasController.getStatus());
		canvas.repaint();
	}

	@Override
	public void showCoordinates(String text) {
		coordinatesField.setText(text);
	}

	@Override
	public void showMode(String text) {
		modeStatusLabel.setText(text);
	}

	@Override
	public void showStrokeWidth(int width) {
		strokeWidthSpinner.setValue(width);
	}

	@Override
	public void selectMode(int mode) {
		modeSelector.setSelectedIndex(mode);
	}

	@Override
	public void markDirty() {
		getCurrentDrawing().setDirty(true);
	}

	@Override
	public void repaintCanvas() {
		canvas.repaint();
	}

	public int selectedMode() {
		return modeSelector.getSelectedIndex();
	}

	public String zoomText() {
		return zoomField.getText();
	}

	public int canvasWidth() {
		return canvas.getWidth();
	}

	public int canvasHeight() {
		return canvas.getHeight();
	}

	public Color chooseColor(String title, Color initialColor) {
		return JColorChooser.showDialog(this, title, initialColor);
	}

	public void showMessage(String message) {
		JOptionPane.showMessageDialog(this, message);
	}

	private boolean confirmDiscardChanges() {
		return !getCurrentDrawing().isDirty() || JOptionPane.showConfirmDialog(this, "Continue with unsaved changes?", "Unsaved changes",
				JOptionPane.YES_NO_OPTION) == JOptionPane.YES_OPTION;
	}

	public void newDrawing() {
		if (confirmDiscardChanges()) {
			replaceDrawing(new Drawing(), UNSAVED_DRAWING_ID, UNTITLED_DRAWING_NAME, false);
			canvasController.resetView();
			refreshProperties();
			refresh();
		}
	}

	public void closeApplication() {
		if (getCurrentDrawing().isDirty()) {
			int choice = JOptionPane.showConfirmDialog(this, "Save changes?", "Exit", JOptionPane.YES_NO_CANCEL_OPTION);
			if (choice == JOptionPane.CANCEL_OPTION || choice == JOptionPane.CLOSED_OPTION) {
				return;
			}
			if (choice == JOptionPane.YES_OPTION && !saveCurrentDrawing(false)) {
				return;
			}
		}
		System.exit(0);
	}

	static List<String[]> readDrawingIndex() throws IOException {
		List<String[]> entries = new ArrayList<>();
		for (String line : readStoredLines(DRAWING_INDEX_FILE)) {
			if (!line.startsWith("#")) {
				entries.add(line.split("\\|", -1));
			}
		}
		return entries;
	}

	private static List<String> readStoredLines(File file) throws IOException {
		List<String> lines = new ArrayList<>();
		if (!file.exists()) {
			return lines;
		}
		try (BufferedReader reader = new BufferedReader(new FileReader(file))) {
			String line;
			while ((line = reader.readLine()) != null) {
				if (!line.trim().isEmpty()) {
					lines.add(line);
				}
			}
		}
		return lines;
	}

	public void openDrawing() {
		if (!confirmDiscardChanges()) {
			return;
		}
		try {
			List<String[]> entries = readDrawingIndex();
			sortByLastModified(entries);
			String[] selectedEntry = chooseSavedDrawing(entries, "Choose a drawing", "Open");
			if (selectedEntry == null) {
				return;
			}

			int drawingId = Integer.parseInt(selectedEntry[0]);
			Drawing drawing = new Drawing();
			int skippedRows = loadDrawingRows(drawing, drawingId, readStoredLines(DRAWING_ELEMENTS_FILE));
			replaceDrawing(drawing, drawingId, selectedEntry[1], false);
			canvasController.resetView();
			refreshProperties();
			refresh();
			if (skippedRows > 0) {
				showMessage("Drawing rows skipped: " + skippedRows);
			}
		} catch (IOException | IllegalArgumentException exception) {
			showMessage("Could not open the drawing. " + exception.getMessage());
		}
	}

	private String[] chooseSavedDrawing(List<String[]> entries, String message, String title) {
		if (entries.isEmpty()) {
			showMessage("No saved drawings.");
			return null;
		}
		String[] labels = new String[entries.size()];
		for (int index = 0; index < entries.size(); index++) {
			String[] entry = entries.get(index);
			labels[index] = entry[0] + " - " + entry[1] + "   (" + entry[2] + ")";
		}
		Object selectedLabel = JOptionPane.showInputDialog(this, message, title, JOptionPane.PLAIN_MESSAGE,
				null, labels, labels[0]);
		int selectedIndex = Arrays.asList(labels).indexOf(selectedLabel);
		return selectedIndex < 0 ? null : entries.get(selectedIndex);
	}

	static int loadDrawingRows(Drawing drawing, int drawingId, List<String> lines) {
		Map<String, Group> groupsByPath = new HashMap<>();
		int skippedRows = 0;
		for (String line : lines) {
			if (line.trim().isEmpty() || line.startsWith("#")) {
				continue;
			}
			String[] columns = line.split("\\|", -1);
			try {
				if (Integer.parseInt(columns[0]) != drawingId) {
					continue;
				}
				ShapeElement shape = parseShapeRow(columns);
				// Older rows can end immediately after the stroke width or group path.
				String groupPath = columns.length > 9 && !columns[9].isEmpty() ? columns[9] : NO_GROUP;
				if (NO_GROUP.equals(groupPath)) {
					drawing.add(shape);
				} else {
					getOrCreateGroup(drawing, groupsByPath, groupPath).add(shape);
				}
			} catch (IllegalArgumentException | IndexOutOfBoundsException exception) {
				skippedRows++;
			}
		}
		return skippedRows;
	}

	private static ShapeElement parseShapeRow(String[] columns) {
		ShapeElement shape = new ShapeElement();
		shape.shapeType = Integer.parseInt(columns[1]);
		shape.originX = Double.parseDouble(columns[2]);
		shape.originY = Double.parseDouble(columns[3]);
		shape.widthOrEndX = Double.parseDouble(columns[4]);
		shape.heightOrEndY = Double.parseDouble(columns[5]);
		shape.strokeColor = parseColor(columns[6]);
		shape.fillColor = NO_VALUE.equals(columns[7]) ? null : parseColor(columns[7]);
		shape.strokeWidth = Integer.parseInt(columns[8]);
		if (columns.length > 10 && !columns[10].isEmpty()) {
			shape.rotationAngleDegrees = Double.parseDouble(columns[10]);
		}
		if (shape.shapeType == CanvasController.MODE_POLYGON) {
			String[] vertices = columns[11].trim().split("\\s+");
			shape.vertexXCoordinates = new double[vertices.length];
			shape.vertexYCoordinates = new double[vertices.length];
			for (int index = 0; index < vertices.length; index++) {
				String[] coordinates = vertices[index].split(";");
				shape.vertexXCoordinates[index] = Double.parseDouble(coordinates[0]);
				shape.vertexYCoordinates[index] = Double.parseDouble(coordinates[1]);
			}
		}
		return shape;
	}

	// A path such as "1/2" represents group 2 inside group 1.
	private static Group getOrCreateGroup(Drawing drawing, Map<String, Group> groupsByPath, String groupPath) {
		Group group = groupsByPath.get(groupPath);
		if (group != null) {
			return group;
		}
		group = new Group();
		groupsByPath.put(groupPath, group);
		int parentSeparator = groupPath.lastIndexOf('/');
		if (parentSeparator >= 0) {
			getOrCreateGroup(drawing, groupsByPath, groupPath.substring(0, parentSeparator)).add(group);
		} else {
			drawing.add(group);
		}
		return group;
	}

	private static void sortByLastModified(List<String[]> entries) {
		SimpleDateFormat dateFormat = new SimpleDateFormat(DATE_FORMAT);
		entries.sort((first, second) -> {
			try {
				return dateFormat.parse(second[2]).compareTo(dateFormat.parse(first[2]));
			} catch (ParseException exception) {
				return 0;
			}
		});
	}

	public void saveDrawing(boolean saveAs) {
		saveCurrentDrawing(saveAs);
	}

	private boolean saveCurrentDrawing(boolean saveAs) {
		Drawing drawing = getCurrentDrawing();

		boolean createEntry = drawing.getId() == UNSAVED_DRAWING_ID || saveAs;
		String nameToSave = drawing.getName();

		if (createEntry) {
			nameToSave = JOptionPane.showInputDialog(this, "Drawing name", drawing.getName());

			if (nameToSave == null || nameToSave.trim().isEmpty()) {
				return false;
			}

			nameToSave = nameToSave.replace("|", "");
		}

		try {
			Files.createDirectories(DATABASE_DIRECTORY.toPath());

			List<String> elementRows = readStoredLines(DRAWING_ELEMENTS_FILE);

			int drawingId = createEntry
					? nextDrawingId(readDrawingIndex(), elementRows)
					: drawing.getId();

			elementRows.removeIf(line -> belongsToDrawing(line, drawingId));

			int[] groupCounter = {0};

			for (Element element : drawing.getElements()) {
				appendElementRows(elementRows, element, drawingId, NO_GROUP, groupCounter);
			}

			writeStoredLines(DRAWING_ELEMENTS_FILE, elementRows);

			if (createEntry) {
				List<String> indexRows = readStoredLines(DRAWING_INDEX_FILE);

				indexRows.add(drawingId + "|" + nameToSave + "|" + formatCurrentDate());

				writeStoredLines(DRAWING_INDEX_FILE, indexRows);
			}

			drawing.setId(drawingId);
			drawing.setName(nameToSave);
			drawing.setDirty(false);

			refresh();
			return true;

		} catch (IOException | IllegalArgumentException exception) {
			showMessage("Could not save the drawing. " + exception.getMessage());
			return false;
		}
	}

	static int nextDrawingId(List<String[]> entries, List<String> elementRows) {
		int highestId = 0;
		for (String[] entry : entries) {
			highestId = Math.max(highestId, Integer.parseInt(entry[0]));
		}
		for (String line : elementRows) {
			highestId = Math.max(highestId, storedDrawingId(line));
		}
		return highestId + 1;
	}

	private static int storedDrawingId(String line) {
		int separator = line.indexOf('|');
		if (separator < 0 || line.startsWith("#")) {
			return UNSAVED_DRAWING_ID;
		}
		try {
			return Integer.parseInt(line.substring(0, separator));
		} catch (NumberFormatException exception) {
			return UNSAVED_DRAWING_ID;
		}
	}

	private static boolean belongsToDrawing(String line, int drawingId) {
		return storedDrawingId(line) == drawingId;
	}

	private static void writeStoredLines(File file, List<String> lines) throws IOException {
		Path destination = file.toPath();
		Path temporaryFile = Files.createTempFile(destination.getParent(), "grafik-", ".tmp");
		try {
			try (BufferedWriter writer = new BufferedWriter(new FileWriter(temporaryFile.toFile()))) {
				for (String line : lines) {
					writer.write(line);
					writer.newLine();
				}
			}
			Files.move(temporaryFile, destination, StandardCopyOption.REPLACE_EXISTING);
		} finally {
			Files.deleteIfExists(temporaryFile);
		}
	}

	private static void appendElementRows(List<String> rows, Element element, int drawingId,
	                                      String groupPath, int[] groupCounter) {
		if (element instanceof Group) {
			int groupId = ++groupCounter[0];
			String childGroupPath = NO_GROUP.equals(groupPath) ? Integer.toString(groupId) : groupPath + "/" + groupId;
			for (Element child : ((Group) element).getChildren()) {
				appendElementRows(rows, child, drawingId, childGroupPath, groupCounter);
			}
		} else {
			rows.add(formatShapeRow((ShapeElement) element, drawingId, groupPath));
		}
	}

	static String formatShapeRow(ShapeElement shape, int drawingId, String groupPath) {
		String vertices = NO_VALUE;
		if (shape.shapeType == CanvasController.MODE_POLYGON) {
			StringJoiner vertexPairs = new StringJoiner(" ");
			for (int index = 0; index < shape.vertexXCoordinates.length; index++) {
				vertexPairs.add(shape.vertexXCoordinates[index] + ";" + shape.vertexYCoordinates[index]);
			}
			vertices = vertexPairs.toString();
		}
		String fill = shape.fillColor == null ? NO_VALUE : formatColor(shape.fillColor);
		return drawingId + "|" + shape.shapeType + "|" + shape.originX + "|" + shape.originY
				+ "|" + shape.widthOrEndX + "|" + shape.heightOrEndY + "|" + formatColor(shape.strokeColor)
				+ "|" + fill + "|" + shape.strokeWidth + "|" + groupPath + "|" + shape.rotationAngleDegrees
				+ "|" + vertices;
	}

	public void exportPng() {
		File destination = chooseExportFile(".png");
		if (destination == null) {
			return;
		}
		List<Element> elements = getCurrentDrawing().getElements();
		if (elements.isEmpty()) {
			showMessage("The drawing is empty.");
			return;
		}

		Rectangle2D bounds = elements.get(0).getBounds();
		for (Element element : elements) {
			bounds = bounds.createUnion(element.getBounds());
		}
		int margin = 20;
		int imageWidth = (int) Math.ceil(bounds.getWidth()) + margin * 2;
		int imageHeight = (int) Math.ceil(bounds.getHeight()) + margin * 2;
		BufferedImage image = new BufferedImage(imageWidth, imageHeight, BufferedImage.TYPE_INT_RGB);
		Graphics2D graphics = image.createGraphics();
		try {
			graphics.setColor(Color.WHITE);
			graphics.fillRect(0, 0, imageWidth, imageHeight);
			graphics.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
			graphics.translate(margin - bounds.getX(), margin - bounds.getY());
			for (Element element : elements) {
				element.draw(graphics);
			}
		} finally {
			graphics.dispose();
		}

		try {
			ImageIO.write(image, "png", destination);
		} catch (IOException exception) {
			showMessage("Could not export PNG. " + exception.getMessage());
		}
	}

	private File chooseExportFile(String extension) {
		JFileChooser chooser = new JFileChooser();
		if (chooser.showSaveDialog(this) != JFileChooser.APPROVE_OPTION) {
			return null;
		}
		File destination = chooser.getSelectedFile();
		return destination.getName().toLowerCase(Locale.ROOT).endsWith(extension)
				? destination : new File(destination.getPath() + extension);
	}

	@Override
	public void refreshProperties() {
		updatingProperties = true;
		try {
			Element selectedElement = canvasController.getSelectedElement();
			boolean singleShapeSelected = selectedElement instanceof ShapeElement
					&& canvasController.getSelectedElements().size() <= 1;
			widthSpinner.setEnabled(singleShapeSelected);
			heightSpinner.setEnabled(singleShapeSelected);
			keepAspectRatioCheckBox.setEnabled(singleShapeSelected);
			if (singleShapeSelected) {
				ShapeElement shape = (ShapeElement) selectedElement;
				Rectangle2D bounds = shape.getBounds();
				widthSpinner.setValue(Math.max((int) Math.round(bounds.getWidth()), 1));
				heightSpinner.setValue(Math.max((int) Math.round(bounds.getHeight()), 1));
				rotationSpinner.setValue((int) ((shape.rotationAngleDegrees % 360 + 360) % 360));
			}
			boolean lineSelected = selectedElement instanceof ShapeElement
					&& ((ShapeElement) selectedElement).shapeType == CanvasController.MODE_LINE;
			noFillCheckBox.setEnabled(!lineSelected);
			fillColorButton.setEnabled(!lineSelected && !noFillCheckBox.isSelected());
		} finally {
			updatingProperties = false;
		}
	}

	public void deleteSavedDrawing() {
		try {
			String[] entry = chooseSavedDrawing(readDrawingIndex(), "Choose a drawing to delete", "Delete drawing");
			if (entry == null || JOptionPane.showConfirmDialog(this, "Delete " + entry[1] + "?",
					"Delete drawing", JOptionPane.YES_NO_OPTION) != JOptionPane.YES_OPTION) {
				return;
			}
			int drawingId = Integer.parseInt(entry[0]);
			for (File file : Arrays.asList(DRAWING_INDEX_FILE, DRAWING_ELEMENTS_FILE)) {
				List<String> lines = readStoredLines(file);
				lines.removeIf(line -> belongsToDrawing(line, drawingId));
				writeStoredLines(file, lines);
			}
			if (drawingId == getCurrentDrawing().getId()) {
				getCurrentDrawing().setId(UNSAVED_DRAWING_ID);
				getCurrentDrawing().setName(UNTITLED_DRAWING_NAME);
			}

		} catch (IOException | IllegalArgumentException exception) {
			showMessage("Could not delete the drawing. " + exception.getMessage());
		}
	}

	// The JSON keys are part of the existing import and export format.
	public void exportJson() {
		File destination = chooseExportFile(".json");
		if (destination == null) {
			return;
		}
		try (BufferedWriter writer = new BufferedWriter(new FileWriter(destination))) {
			writer.write(formatDrawingJson(getCurrentDrawing(), getCurrentDrawing().getName()));		} catch (IOException exception) {
			showMessage("Could not export JSON. " + exception.getMessage());
		}
	}

	static String formatDrawingJson(Drawing drawing, String drawingName) {
		StringBuilder json = new StringBuilder();
		json.append("{\n  \"naziv\": ").append(quoteJsonString(drawingName)).append(",\n  \"elementi\": [\n");
		appendJsonElements(json, drawing.getElements(), "    ");
		return json.append("\n  ]\n}\n").toString();
	}

	private static void appendJsonElements(StringBuilder json, List<Element> elements, String indent) {
		for (int index = 0; index < elements.size(); index++) {
			Element element = elements.get(index);
			if (element instanceof Group) {
				json.append(indent).append("{\n").append(indent).append("  \"grupa\": [\n");
				appendJsonElements(json, ((Group) element).getChildren(), indent + "    ");
				json.append("\n").append(indent).append("  ]\n").append(indent).append("}");
			} else {
				ShapeElement shape = (ShapeElement) element;
				json.append(indent).append("{ \"tip\": ").append(shape.shapeType)
						.append(", \"x\": ").append(shape.originX)
						.append(", \"y\": ").append(shape.originY)
						.append(", \"w\": ").append(shape.widthOrEndX)
						.append(", \"h\": ").append(shape.heightOrEndY)
						.append(", \"boja\": ").append(quoteJsonString(formatColor(shape.strokeColor)))
						.append(", \"fill\": ").append(shape.fillColor == null
								? "null" : quoteJsonString(formatColor(shape.fillColor)))
						.append(", \"debljina\": ").append(shape.strokeWidth)
						.append(", \"ugao\": ").append(shape.rotationAngleDegrees);
				if (shape.shapeType == CanvasController.MODE_POLYGON) {
					StringJoiner vertices = new StringJoiner(", ", "[", "]");
					for (int vertexIndex = 0; vertexIndex < shape.vertexXCoordinates.length; vertexIndex++) {
						vertices.add("[" + shape.vertexXCoordinates[vertexIndex] + ", "
								+ shape.vertexYCoordinates[vertexIndex] + "]");
					}
					json.append(", \"tacke\": ").append(vertices);
				}
				json.append(" }");
			}
			if (index < elements.size() - 1) {
				json.append(",\n");
			}
		}
	}

	private static String quoteJsonString(String value) {
		StringBuilder quoted = new StringBuilder("\"");
		for (int index = 0; index < value.length(); index++) {
			char character = value.charAt(index);
			if (character == '"' || character == '\\') {
				quoted.append('\\').append(character);
			} else if (character < ' ') {
				quoted.append(String.format("\\u%04x", (int) character));
			} else {
				quoted.append(character);
			}
		}
		return quoted.append('"').toString();
	}

	public void importJson() {
		JFileChooser chooser = new JFileChooser();
		if (chooser.showOpenDialog(this) != JFileChooser.APPROVE_OPTION) {
			return;
		}

		try (BufferedReader reader = new BufferedReader(new FileReader(chooser.getSelectedFile()))) {
			StringBuilder json = new StringBuilder();
			String line;
			while ((line = reader.readLine()) != null) {
				json.append(line).append('\n');
			}

			Map<?, ?> document = (Map<?, ?>) new JsonParser(json.toString()).parseValue();
			Drawing drawing = parseDrawingJson(document);
			String importedName = document.get("naziv") == null ? "Imported" : (String) document.get("naziv");
			replaceDrawing(drawing, UNSAVED_DRAWING_ID, importedName, true);
			refreshProperties();
			refresh();
		} catch (IOException | RuntimeException exception) {
			showMessage("Could not import JSON. " + exception.getMessage());
		}
	}

	static Drawing parseDrawingJson(Map<?, ?> document) {
		Drawing drawing = new Drawing();
		for (Object value : (List<?>) document.get("elementi")) {
			drawing.add(parseJsonElement((Map<?, ?>) value));
		}
		return drawing;
	}

	private static Element parseJsonElement(Map<?, ?> entry) {
		if (entry.containsKey("grupa")) {
			Group group = new Group();
			for (Object child : (List<?>) entry.get("grupa")) {
				group.add(parseJsonElement((Map<?, ?>) child));
			}
			return group;
		}
		ShapeElement shape = new ShapeElement();
		shape.shapeType = ((Number) entry.get("tip")).intValue();
		shape.originX = ((Number) entry.get("x")).doubleValue();
		shape.originY = ((Number) entry.get("y")).doubleValue();
		shape.widthOrEndX = ((Number) entry.get("w")).doubleValue();
		shape.heightOrEndY = ((Number) entry.get("h")).doubleValue();
		shape.strokeColor = parseColor((String) entry.get("boja"));
		shape.fillColor = entry.get("fill") == null ? null : parseColor((String) entry.get("fill"));
		shape.strokeWidth = ((Number) entry.get("debljina")).intValue();
		if (entry.get("ugao") != null) {
			shape.rotationAngleDegrees = ((Number) entry.get("ugao")).doubleValue();
		}
		if (shape.shapeType == CanvasController.MODE_POLYGON) {
			List<?> vertices = (List<?>) entry.get("tacke");
			shape.vertexXCoordinates = new double[vertices.size()];
			shape.vertexYCoordinates = new double[vertices.size()];
			for (int index = 0; index < vertices.size(); index++) {
				List<?> vertex = (List<?>) vertices.get(index);
				shape.vertexXCoordinates[index] = ((Number) vertex.get(0)).doubleValue();
				shape.vertexYCoordinates[index] = ((Number) vertex.get(1)).doubleValue();
			}
		}
		return shape;
	}

	static final class JsonParser {
		private final String source;
		private int position;

		JsonParser(String source) {
			this.source = source;
		}

		Object parseValue() {
			skipWhitespace();
			char firstCharacter = source.charAt(position);
			switch (firstCharacter) {
				case '{':
					return parseObject();
				case '[':
					return parseArray();
				case '"':
					return parseString();
				default:
					if (source.startsWith("null", position)) {
						position += 4;
						return null;
					}
					if (source.startsWith("true", position)) {
						position += 4;
						return Boolean.TRUE;
					}
					if (source.startsWith("false", position)) {
						position += 5;
						return Boolean.FALSE;
					}
					int start = position;
					while (position < source.length()
							&& "+-0123456789.eE".indexOf(source.charAt(position)) >= 0) {
						position++;
					}
					return Double.parseDouble(source.substring(start, position));
			}
		}

		private Map<String, Object> parseObject() {
			Map<String, Object> entries = new LinkedHashMap<>();
			position++;
			if (consume('}')) {
				return entries;
			}
			do {
				skipWhitespace();
				String key = parseString();
				expect(':');
				entries.put(key, parseValue());
			} while (consume(','));
			expect('}');
			return entries;
		}

		private List<Object> parseArray() {
			List<Object> values = new ArrayList<>();
			position++;
			if (consume(']')) {
				return values;
			}
			do {
				values.add(parseValue());
			} while (consume(','));
			expect(']');
			return values;
		}

		private String parseString() {
			expect('"');
			StringBuilder value = new StringBuilder();
			while (position < source.length()) {
				char character = source.charAt(position++);
				if (character == '"') {
					return value.toString();
				}
				value.append(character == '\\' ? parseEscape() : character);
			}
			throw new IllegalArgumentException("Unterminated JSON string.");
		}

		private char parseEscape() {
			char escaped = source.charAt(position++);
			switch (escaped) {
				case 'b':
					return '\b';
				case 'f':
					return '\f';
				case 'n':
					return '\n';
				case 'r':
					return '\r';
				case 't':
					return '\t';
				case 'u':
					if (position + 4 <= source.length()) {
						try {
							char character = (char) Integer.parseInt(source.substring(position, position + 4), 16);
							position += 4;
							return character;
						} catch (NumberFormatException exception) {
							// Earlier exports did not escape literal backslashes.
						}
					}
					return escaped;
				default:
					return escaped;
			}
		}

		private void expect(char expected) {
			if (!consume(expected)) {
				throw new IllegalArgumentException("Expected '" + expected + "' at position " + position);
			}
		}

		private boolean consume(char expected) {
			skipWhitespace();
			if (position < source.length() && source.charAt(position) == expected) {
				position++;
				return true;
			}
			return false;
		}

		private void skipWhitespace() {
			while (position < source.length() && Character.isWhitespace(source.charAt(position))) {
				position++;
			}
		}
	}

	private static String formatCurrentDate() {
		return new SimpleDateFormat(DATE_FORMAT).format(new Date());
	}

	private static Color parseColor(String rgb) {
		String[] channels = rgb.split(",");
		return new Color(Integer.parseInt(channels[0]), Integer.parseInt(channels[1]), Integer.parseInt(channels[2]));
	}

	private static String formatColor(Color color) {
		return color.getRed() + "," + color.getGreen() + "," + color.getBlue();
	}

	public void createBackup() {
		try {
			writeBackup();
			showMessage("Backup created.");
		} catch (IOException exception) {
			showMessage("Could not create the backup. " + exception.getMessage());
		}
	}

	private void writeAutomaticBackup() {
		try {
			writeBackup();
		} catch (IOException exception) {
			exception.printStackTrace();
		}
	}

	private void writeBackup() throws IOException {
		try (ObjectOutputStream output = new ObjectOutputStream(new FileOutputStream(BACKUP_FILE_NAME))) {
			output.writeObject(getCurrentDrawing());
		}
	}

	public void restoreBackup() {
		Drawing drawing;
		try (ObjectInputStream input = new ObjectInputStream(new FileInputStream(BACKUP_FILE_NAME))) {
			drawing = (Drawing) input.readObject();
		} catch (IOException | ClassNotFoundException | ClassCastException exception) {
			showMessage("Could not restore the backup. " + exception.getMessage());
			return;
		}
		replaceDrawing(drawing, getCurrentDrawing().getId(), getCurrentDrawing().getName(), true);		refreshProperties();
		refresh();
	}

	static List<ShapeElement> collectShapes(Group group) {
		List<ShapeElement> shapes = new ArrayList<>();
		for (Element child : group.getChildren()) {
			if (child instanceof Group) {
				shapes.addAll(collectShapes((Group) child));
			} else {
				shapes.add((ShapeElement) child);
			}
		}
		return shapes;
	}

	static double calculateTotalArea() {
		double area = 0;
		for (Element element : getCurrentDrawing().getElements()) {
			if (!(element instanceof ShapeElement)) {
				continue;
			}
			ShapeElement shape = (ShapeElement) element;
			if (shape.shapeType == CanvasController.MODE_RECTANGLE) {
				area += shape.widthOrEndX * shape.heightOrEndY;
			} else if (shape.shapeType == CanvasController.MODE_ELLIPSE) {
				area += Math.PI * (shape.widthOrEndX / 2) * (shape.heightOrEndY / 2);
			}
		}
		return area;
	}

	public static void main(String[] args) {
		try {
			UIManager.setLookAndFeel(UIManager.getCrossPlatformLookAndFeelClassName());
		} catch (ReflectiveOperationException | UnsupportedLookAndFeelException exception) {
			// Use the default look and feel if the cross-platform one is unavailable.
		}
		SwingUtilities.invokeLater(() -> Main.getInstance().setVisible(true));
	}
}
