package app.notekea.ktlint.rules

import com.pinterest.ktlint.rule.engine.core.api.ElementType.BINARY_EXPRESSION
import com.pinterest.ktlint.rule.engine.core.api.ElementType.BLOCK
import com.pinterest.ktlint.rule.engine.core.api.ElementType.BOOLEAN_CONSTANT
import com.pinterest.ktlint.rule.engine.core.api.ElementType.CALLABLE_REFERENCE_EXPRESSION
import com.pinterest.ktlint.rule.engine.core.api.ElementType.CALL_EXPRESSION
import com.pinterest.ktlint.rule.engine.core.api.ElementType.CHARACTER_CONSTANT
import com.pinterest.ktlint.rule.engine.core.api.ElementType.DIVEQ
import com.pinterest.ktlint.rule.engine.core.api.ElementType.EQ
import com.pinterest.ktlint.rule.engine.core.api.ElementType.EQEQ
import com.pinterest.ktlint.rule.engine.core.api.ElementType.EXCL
import com.pinterest.ktlint.rule.engine.core.api.ElementType.EXCLEQ
import com.pinterest.ktlint.rule.engine.core.api.ElementType.FLOAT_CONSTANT
import com.pinterest.ktlint.rule.engine.core.api.ElementType.FUNCTION_LITERAL
import com.pinterest.ktlint.rule.engine.core.api.ElementType.GT
import com.pinterest.ktlint.rule.engine.core.api.ElementType.GTEQ
import com.pinterest.ktlint.rule.engine.core.api.ElementType.INTEGER_CONSTANT
import com.pinterest.ktlint.rule.engine.core.api.ElementType.LAMBDA_ARGUMENT
import com.pinterest.ktlint.rule.engine.core.api.ElementType.LAMBDA_EXPRESSION
import com.pinterest.ktlint.rule.engine.core.api.ElementType.LT
import com.pinterest.ktlint.rule.engine.core.api.ElementType.LTEQ
import com.pinterest.ktlint.rule.engine.core.api.ElementType.MINUSEQ
import com.pinterest.ktlint.rule.engine.core.api.ElementType.MULTEQ
import com.pinterest.ktlint.rule.engine.core.api.ElementType.NULL
import com.pinterest.ktlint.rule.engine.core.api.ElementType.OPERATION_REFERENCE
import com.pinterest.ktlint.rule.engine.core.api.ElementType.PLUSEQ
import com.pinterest.ktlint.rule.engine.core.api.ElementType.PREFIX_EXPRESSION
import com.pinterest.ktlint.rule.engine.core.api.ElementType.REFERENCE_EXPRESSION
import com.pinterest.ktlint.rule.engine.core.api.ElementType.STRING_TEMPLATE
import com.pinterest.ktlint.rule.engine.core.api.ElementType.THIS_EXPRESSION
import com.pinterest.ktlint.rule.engine.core.api.ElementType.VALUE_ARGUMENT
import com.pinterest.ktlint.rule.engine.core.api.ElementType.VALUE_ARGUMENT_LIST
import com.pinterest.ktlint.rule.engine.core.api.ElementType.VALUE_ARGUMENT_NAME
import org.jetbrains.kotlin.com.intellij.lang.ASTNode

private const val MAX_CHAIN_LINKS = 2
private const val MAX_SIMPLE_CALL_ARGUMENTS = 1

private val assignments = setOf(
    DIVEQ,
    EQ,
    MINUSEQ,
    MULTEQ,
    PLUSEQ
)
private val comparisons = setOf(
    EQEQ,
    EXCLEQ,
    GT,
    GTEQ,
    LT,
    LTEQ
)
private val nameTypes = setOf(
    BOOLEAN_CONSTANT,
    CHARACTER_CONSTANT,
    FLOAT_CONSTANT,
    INTEGER_CONSTANT,
    NULL,
    REFERENCE_EXPRESSION,
    STRING_TEMPLATE,
    THIS_EXPRESSION
)

/** Whether the expression is a name, a constant or a path of properties: `it.file.path`. */
internal fun ASTNode.isPropertyPath(): Boolean = when (elementType) {
    in nameTypes -> true

    in chainTypes -> codeChildren().let { parts ->
        parts.first().isPropertyPath() && parts.last().elementType == REFERENCE_EXPRESSION
    }

    else -> false
}

/**
 * Whether a lambda may hold the statement on its own line: a property path, or a call or an assignment on one
 * line that no other rule would break (no lambda inside but `{}`, no chain of three `.` with two calls that take
 * arguments, no call of two named arguments that are not all simple).
 */
internal fun ASTNode.isShortStatement(): Boolean {
    val isAssignment = elementType == BINARY_EXPRESSION &&
        findChildByType(OPERATION_REFERENCE)?.firstChildNode?.elementType in assignments
    val isCall = elementType == CALL_EXPRESSION || elementType in chainTypes
    val parts = descendants()
    val staysWhole = !text.contains(other = LINE_BREAK) &&
        parts.none { it.elementType == FUNCTION_LITERAL && !it.isEmptyLambda() } &&
        parts.none { it.isSplitChain() || it.isSpreadCall() }
    return isPropertyPath() || isPlainTest() || ((isAssignment || isCall) && staysWhole)
}

/** Whether the expression is a negated path or a comparison of two paths: `!it.isDone`, `it.index == row.index`. */
private fun ASTNode.isPlainTest(): Boolean {
    val operator = findChildByType(OPERATION_REFERENCE)?.firstChildNode?.elementType
    val parts = codeChildren().filter { it.elementType != OPERATION_REFERENCE }
    return when (elementType) {
        PREFIX_EXPRESSION -> operator == EXCL && parts.single().isPropertyPath()
        BINARY_EXPRESSION -> operator in comparisons && parts.all { it.isPropertyPath() }
        else -> false
    }
}

/**
 * Whether a call's argument may share a line with the others: a name, a constant, a path of properties, a
 * reference, `{}`, or a call of its own (no receiver) with at most one argument that is simple too:
 * `keyOf(group = group)`. A sum, a chain of calls or a lambda with a body is not.
 */
internal fun ASTNode.isSimpleArgument(): Boolean {
    val expression = codeChildren().lastOrNull() ?: return false
    return expression.isSimpleExpression()
}

private fun ASTNode.isSimpleExpression(): Boolean = when (elementType) {
    CALLABLE_REFERENCE_EXPRESSION -> true
    LAMBDA_EXPRESSION -> findChildByType(FUNCTION_LITERAL)?.isEmptyLambda() == true
    CALL_EXPRESSION -> isSimpleCall()
    else -> isPropertyPath()
}

private fun ASTNode.isSimpleCall(): Boolean {
    val arguments = findChildByType(VALUE_ARGUMENT_LIST)
        ?.getChildren(null)
        ?.filter { it.elementType == VALUE_ARGUMENT }
        .orEmpty()
    return findChildByType(LAMBDA_ARGUMENT) == null &&
        arguments.size <= MAX_SIMPLE_CALL_ARGUMENTS &&
        arguments.all { it.isSimpleArgument() }
}

private fun ASTNode.isEmptyLambda(): Boolean =
    findChildByType(BLOCK)?.codeChildren().isNullOrEmpty()

/** Whether the node is a chain the chain rule puts one segment per line: three `.` and two calls with arguments. */
private fun ASTNode.isSplitChain(): Boolean =
    chainLinks() > MAX_CHAIN_LINKS && chainCallsWithArguments() > 1

/** Whether the node is a call the named-arguments rule spreads: two named arguments, not all simple. */
private fun ASTNode.isSpreadCall(): Boolean {
    if (elementType != VALUE_ARGUMENT_LIST) {
        return false
    }
    val arguments = getChildren(null).filter { it.elementType == VALUE_ARGUMENT }
    val named = arguments.count { it.findChildByType(VALUE_ARGUMENT_NAME) != null }
    return named > MAX_SIMPLE_CALL_ARGUMENTS && !arguments.all { it.isSimpleArgument() }
}

private fun ASTNode.descendants(): List<ASTNode> =
    listOf(this) + getChildren(null).flatMap { it.descendants() }

/** How many `.` the chain that ends at the node has, its receiver's included. */
internal fun ASTNode.chainLinks(): Int =
    generateSequence(seed = this.takeIf { it.elementType in chainTypes }) { link ->
        link.firstChildNode.takeIf { it.elementType in chainTypes }
    }.count()

/** How many calls of the chain that ends at the node take arguments, in parentheses or a lambda. */
internal fun ASTNode.chainCallsWithArguments(): Int =
    generateSequence(seed = this.takeIf { it.elementType in chainTypes }) { link ->
        link.firstChildNode.takeIf { it.elementType in chainTypes }
    }.flatMap { link -> listOf(link.firstChildNode, link.lastChildNode) }
        .distinct()
        .count { it.isCallWithArguments() }

private fun ASTNode.isCallWithArguments(): Boolean {
    val hasArguments = findChildByType(VALUE_ARGUMENT_LIST)
        ?.getChildren(null)
        ?.any { it.elementType == VALUE_ARGUMENT } == true
    return elementType == CALL_EXPRESSION && (hasArguments || findChildByType(LAMBDA_ARGUMENT) != null)
}
