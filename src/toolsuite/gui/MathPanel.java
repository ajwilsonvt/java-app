package toolsuite.gui;

import java.awt.FlowLayout;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JTextField;
import toolsuite.math.Summation;

final class MathPanel extends JPanel {

    private static final long serialVersionUID = 1L;

    MathPanel() {
        super(new FlowLayout(FlowLayout.LEFT, 12, 12));
        JTextField input = new JTextField(14);
        input.getAccessibleContext().setAccessibleName("n");
        JButton compute = new JButton("Sum 1 to n");
        compute.setMnemonic('S');
        JLabel result = new JLabel(" ");
        result.getAccessibleContext().setAccessibleName("Result");
        JLabel label = new JLabel("n:");
        label.setLabelFor(input);

        Runnable run = () -> {
            try {
                long n = Summation.parseN(input.getText());
                result.setText(String.format("1 + 2 + ... + %,d = %,d", n, Summation.sumTo(n)));
            } catch (IllegalArgumentException e) {
                result.setText(e.getMessage());
            }
        };
        input.addActionListener(event -> run.run());
        compute.addActionListener(event -> run.run());

        add(label);
        add(input);
        add(compute);
        add(result);
    }
}
