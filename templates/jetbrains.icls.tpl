<scheme name="Omarchy" version="142" parent_scheme="Darcula">
  <metaInfo>
    <property name="omarchyType">{{ theme_type }}</property>
  </metaInfo>
  <colors>
    <option name="CARET_COLOR" value="{{ cursor_strip }}" />
    <option name="CARET_ROW_COLOR" value="{{ mix_strip background foreground 6% }}" />
    <option name="GUTTER_BACKGROUND" value="{{ background_strip }}" />
    <option name="INDENT_GUIDE" value="{{ mix_strip background foreground 15% }}" />
    <option name="SELECTED_INDENT_GUIDE" value="{{ mix_strip background foreground 35% }}" />
    <option name="LINE_NUMBERS_COLOR" value="{{ muted_strip }}" />
    <option name="LINE_NUMBER_ON_CARET_ROW_COLOR" value="{{ foreground_strip }}" />
    <option name="SELECTION_BACKGROUND" value="{{ selection_background_strip }}" />
    <option name="SELECTION_FOREGROUND" value="{{ selection_foreground_strip }}" />
    <option name="WHITESPACES" value="{{ mix_strip background foreground 25% }}" />
    <option name="RIGHT_MARGIN_COLOR" value="{{ mix_strip background foreground 15% }}" />
    <option name="MATCHED_BRACES_BACKGROUND" value="{{ mix_strip background accent 35% }}" />
    <option name="ADDED_LINES_COLOR" value="{{ green_strip }}" />
    <option name="MODIFIED_LINES_COLOR" value="{{ blue_strip }}" />
    <option name="DELETED_LINES_COLOR" value="{{ red_strip }}" />
    <option name="ERROR_HINT" value="{{ red_strip }}" />
    <option name="WARNING_HINT" value="{{ yellow_strip }}" />
  </colors>
  <attributes>
    <option name="TEXT">
      <value>
        <option name="FOREGROUND" value="{{ foreground_strip }}" />
        <option name="BACKGROUND" value="{{ background_strip }}" />
      </value>
    </option>
    <option name="DEFAULT_KEYWORD"><value><option name="FOREGROUND" value="{{ bright_magenta_strip }}" /></value></option>
    <option name="DEFAULT_STRING"><value><option name="FOREGROUND" value="{{ green_strip }}" /></value></option>
    <option name="DEFAULT_NUMBER"><value><option name="FOREGROUND" value="{{ orange_strip }}" /></value></option>
    <option name="DEFAULT_COMMENT"><value><option name="FOREGROUND" value="{{ muted_strip }}" /><option name="FONT_TYPE" value="2" /></value></option>
    <option name="DEFAULT_DOC_COMMENT"><value><option name="FOREGROUND" value="{{ muted_strip }}" /><option name="FONT_TYPE" value="2" /></value></option>
    <option name="DEFAULT_DOC_COMMENT_TAG"><value><option name="FOREGROUND" value="{{ cyan_strip }}" /></value></option>
    <option name="DEFAULT_FUNCTION_DECLARATION"><value><option name="FOREGROUND" value="{{ blue_strip }}" /></value></option>
    <option name="DEFAULT_FUNCTION_CALL"><value><option name="FOREGROUND" value="{{ blue_strip }}" /></value></option>
    <option name="DEFAULT_CLASS_NAME"><value><option name="FOREGROUND" value="{{ yellow_strip }}" /></value></option>
    <option name="DEFAULT_INTERFACE_NAME"><value><option name="FOREGROUND" value="{{ yellow_strip }}" /></value></option>
    <option name="DEFAULT_CONSTANT"><value><option name="FOREGROUND" value="{{ orange_strip }}" /></value></option>
    <option name="DEFAULT_INSTANCE_FIELD"><value><option name="FOREGROUND" value="{{ cyan_strip }}" /></value></option>
    <option name="DEFAULT_STATIC_FIELD"><value><option name="FOREGROUND" value="{{ cyan_strip }}" /><option name="FONT_TYPE" value="2" /></value></option>
    <option name="DEFAULT_PARAMETER"><value><option name="FOREGROUND" value="{{ cyan_strip }}" /></value></option>
    <option name="DEFAULT_METADATA"><value><option name="FOREGROUND" value="{{ blue_strip }}" /></value></option>
    <option name="DEFAULT_OPERATION_SIGN"><value><option name="FOREGROUND" value="{{ bright_blue_strip }}" /></value></option>
    <option name="DEFAULT_BRACES"><value><option name="FOREGROUND" value="{{ foreground_strip }}" /></value></option>
    <option name="DEFAULT_BRACKETS"><value><option name="FOREGROUND" value="{{ foreground_strip }}" /></value></option>
    <option name="DEFAULT_PARENTHS"><value><option name="FOREGROUND" value="{{ foreground_strip }}" /></value></option>
    <option name="DEFAULT_SEMICOLON"><value><option name="FOREGROUND" value="{{ muted_strip }}" /></value></option>
    <option name="DEFAULT_COMMA"><value><option name="FOREGROUND" value="{{ muted_strip }}" /></value></option>
    <option name="DEFAULT_IDENTIFIER"><value><option name="FOREGROUND" value="{{ foreground_strip }}" /></value></option>
    <option name="DEFAULT_TAG"><value><option name="FOREGROUND" value="{{ red_strip }}" /></value></option>
    <option name="DEFAULT_ATTRIBUTE"><value><option name="FOREGROUND" value="{{ yellow_strip }}" /></value></option>
    <option name="DEFAULT_VALID_STRING_ESCAPE"><value><option name="FOREGROUND" value="{{ bright_cyan_strip }}" /></value></option>
    <option name="DEFAULT_INVALID_STRING_ESCAPE"><value><option name="FOREGROUND" value="{{ red_strip }}" /></value></option>
    <option name="HYPERLINK_ATTRIBUTES"><value><option name="FOREGROUND" value="{{ accent_strip }}" /><option name="EFFECT_COLOR" value="{{ accent_strip }}" /><option name="EFFECT_TYPE" value="1" /></value></option>
    <option name="CTRL_CLICKABLE"><value><option name="FOREGROUND" value="{{ accent_strip }}" /><option name="EFFECT_COLOR" value="{{ accent_strip }}" /><option name="EFFECT_TYPE" value="1" /></value></option>
    <option name="ERRORS_ATTRIBUTES"><value><option name="EFFECT_COLOR" value="{{ red_strip }}" /><option name="EFFECT_TYPE" value="2" /></value></option>
    <option name="WARNING_ATTRIBUTES"><value><option name="BACKGROUND" value="{{ mix_strip background yellow 15% }}" /><option name="EFFECT_COLOR" value="{{ yellow_strip }}" /><option name="EFFECT_TYPE" value="2" /></value></option>
    <option name="WEAK_WARNING_ATTRIBUTES"><value><option name="EFFECT_COLOR" value="{{ yellow_strip }}" /><option name="EFFECT_TYPE" value="2" /></value></option>
    <option name="DEPRECATED_ATTRIBUTES"><value><option name="EFFECT_COLOR" value="{{ muted_strip }}" /><option name="EFFECT_TYPE" value="3" /></value></option>
    <option name="UNMATCHED_BRACE_ATTRIBUTES"><value><option name="BACKGROUND" value="{{ mix_strip background red 35% }}" /></value></option>
    <option name="SEARCH_RESULT_ATTRIBUTES"><value><option name="BACKGROUND" value="{{ mix_strip background accent 35% }}" /></value></option>
    <option name="TEXT_SEARCH_RESULT_ATTRIBUTES"><value><option name="BACKGROUND" value="{{ mix_strip background accent 35% }}" /></value></option>
    <option name="WRITE_IDENTIFIER_UNDER_CARET_ATTRIBUTES"><value><option name="BACKGROUND" value="{{ mix_strip background accent 25% }}" /></value></option>
    <option name="IDENTIFIER_UNDER_CARET_ATTRIBUTES"><value><option name="BACKGROUND" value="{{ mix_strip background accent 18% }}" /></value></option>
    <option name="TODO_DEFAULT_ATTRIBUTES"><value><option name="FOREGROUND" value="{{ cyan_strip }}" /><option name="FONT_TYPE" value="3" /></value></option>
    <option name="DIFF_INSERTED"><value><option name="BACKGROUND" value="{{ mix_strip background green 18% }}" /></value></option>
    <option name="DIFF_DELETED"><value><option name="BACKGROUND" value="{{ mix_strip background red 18% }}" /></value></option>
    <option name="DIFF_MODIFIED"><value><option name="BACKGROUND" value="{{ mix_strip background blue 18% }}" /></value></option>
    <option name="DIFF_CONFLICT"><value><option name="BACKGROUND" value="{{ mix_strip background orange 18% }}" /></value></option>
    <option name="CONSOLE_NORMAL_OUTPUT"><value><option name="FOREGROUND" value="{{ foreground_strip }}" /></value></option>
    <option name="CONSOLE_ERROR_OUTPUT"><value><option name="FOREGROUND" value="{{ red_strip }}" /></value></option>
    <option name="CONSOLE_BLACK_OUTPUT"><value><option name="FOREGROUND" value="{{ color0_strip }}" /></value></option>
    <option name="CONSOLE_RED_OUTPUT"><value><option name="FOREGROUND" value="{{ color1_strip }}" /></value></option>
    <option name="CONSOLE_GREEN_OUTPUT"><value><option name="FOREGROUND" value="{{ color2_strip }}" /></value></option>
    <option name="CONSOLE_YELLOW_OUTPUT"><value><option name="FOREGROUND" value="{{ color3_strip }}" /></value></option>
    <option name="CONSOLE_BLUE_OUTPUT"><value><option name="FOREGROUND" value="{{ color4_strip }}" /></value></option>
    <option name="CONSOLE_MAGENTA_OUTPUT"><value><option name="FOREGROUND" value="{{ color5_strip }}" /></value></option>
    <option name="CONSOLE_CYAN_OUTPUT"><value><option name="FOREGROUND" value="{{ color6_strip }}" /></value></option>
    <option name="CONSOLE_GRAY_OUTPUT"><value><option name="FOREGROUND" value="{{ color7_strip }}" /></value></option>
    <option name="CONSOLE_DARKGRAY_OUTPUT"><value><option name="FOREGROUND" value="{{ color8_strip }}" /></value></option>
    <option name="CONSOLE_RED_BRIGHT_OUTPUT"><value><option name="FOREGROUND" value="{{ color9_strip }}" /></value></option>
    <option name="CONSOLE_GREEN_BRIGHT_OUTPUT"><value><option name="FOREGROUND" value="{{ color10_strip }}" /></value></option>
    <option name="CONSOLE_YELLOW_BRIGHT_OUTPUT"><value><option name="FOREGROUND" value="{{ color11_strip }}" /></value></option>
    <option name="CONSOLE_BLUE_BRIGHT_OUTPUT"><value><option name="FOREGROUND" value="{{ color12_strip }}" /></value></option>
    <option name="CONSOLE_MAGENTA_BRIGHT_OUTPUT"><value><option name="FOREGROUND" value="{{ color13_strip }}" /></value></option>
    <option name="CONSOLE_CYAN_BRIGHT_OUTPUT"><value><option name="FOREGROUND" value="{{ color14_strip }}" /></value></option>
    <option name="CONSOLE_WHITE_OUTPUT"><value><option name="FOREGROUND" value="{{ color15_strip }}" /></value></option>
  </attributes>
</scheme>
